package com.arijeet.cleanscan.feature.pdfstudio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MergeType
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Square
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arijeet.cleanscan.core.designsystem.adaptive.CleanScanWidthClass
import com.arijeet.cleanscan.core.designsystem.adaptive.rememberCleanScanWidthClass
import com.arijeet.cleanscan.core.designsystem.components.CautionSignedBadge
import com.arijeet.cleanscan.core.designsystem.components.CleanScanPdfAppIcon
import com.arijeet.cleanscan.core.designsystem.components.CleanScanPdfHeaderTitle
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveConnectedButtonGroup
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveDialogActionRow
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveFloatingToolDock
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveFloatingToolRail
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingFilterChip
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingIconButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingTonalButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingTonalIconButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveNavItem
import com.arijeet.cleanscan.core.designsystem.components.ExpressivePrimaryButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveSwitch
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveWavyLinearIndicator
import com.arijeet.cleanscan.core.designsystem.components.PrivacyTrustBadge
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanMonoMetricStyle
import com.arijeet.cleanscan.core.designsystem.theme.LocalCleanScanColors
import com.arijeet.cleanscan.core.designsystem.theme.withTabularNumerals
import com.arijeet.cleanscan.core.domain.model.FileSizeFormatter
import com.arijeet.cleanscan.core.domain.model.NormalizedPoint
import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.OcrElement
import com.arijeet.cleanscan.core.domain.model.PdfFontFamily
import com.arijeet.cleanscan.core.domain.model.PdfShapeKind
import com.arijeet.cleanscan.core.domain.model.ReadingMode
import com.arijeet.cleanscan.core.domain.model.RedactionBox
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class StagedOptimizeResult(
    val tempPath: String,
    val suggestedName: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val dialogTitle: String,
)

private enum class PdfToolSheet {
    NONE,
    EDIT,
    ORGANIZE,
    PROTECT,
    CONVERT,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfStudioRoute(
    initialPdfPath: String? = null,
    isVaultReadOnly: Boolean = false,
    vaultTitle: String? = null,
    viewModel: PdfStudioViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val widthClass = rememberCleanScanWidthClass()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val vaultEnabled by viewModel.vaultEnabled.collectAsStateWithLifecycle()
    val signaturePresets by viewModel.signaturePresets.collectAsStateWithLifecycle()
    var activeSheet by rememberSaveable { mutableStateOf(PdfToolSheet.NONE) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var saveFileNameInput by rememberSaveable { mutableStateOf("") }
    var showAddTextDialog by rememberSaveable { mutableStateOf(false) }
    var editingTextAnnotationId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddShapeDialog by rememberSaveable { mutableStateOf(false) }
    var showSignaturePad by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var pendingSafCopyOutput by remember { mutableStateOf<PdfOperationOutput?>(null) }
    var pendingTextExportContent by remember { mutableStateOf<String?>(null) }
    var showTextExportDialog by rememberSaveable { mutableStateOf(false) }
    var pendingSingleImageExport by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var pendingStagedOptimize by remember { mutableStateOf<StagedOptimizeResult?>(null) }
    var optimizeFileNameInput by rememberSaveable { mutableStateOf("") }
    var lockedPdfPasswordInput by rememberSaveable { mutableStateOf("") }

    val exportDir = File(context.filesDir, "documents").apply { mkdirs() }
    val sigDir = remember { File(context.cacheDir, "signatures").apply { mkdirs() } }
    val overlayImgDir = remember { File(context.cacheDir, "overlay_images").apply { mkdirs() } }

    // Dirty-state Back guard: never silently discard unsaved edits!
    BackHandler(enabled = !isVaultReadOnly && state.capabilities.showDirtyBackConfirm) {
        showDiscardDialog = true
    }

    val saveStagedOptimizeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri ->
        val staged = pendingStagedOptimize
        pendingStagedOptimize = null
        if (staged != null) {
            val src = File(staged.tempPath)
            if (targetUri != null && src.exists()) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        targetUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
                val copied = runCatching {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        src.inputStream().use { input -> input.copyTo(out) }
                        out.flush()
                        true
                    } ?: false
                }.getOrDefault(false)
                if (copied) {
                    val savedStem = resolvePdfDisplayStem(context, targetUri) ?: optimizeFileNameInput.trim()
                    viewModel.commitSavedPdfUriToLibrary(
                        savedStorageUri = targetUri.toString(),
                        title = savedStem,
                        sizeBytes = staged.sizeBytes,
                        pageCount = staged.pageCount,
                    )
                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                }
            }
            runCatching { src.delete() }
        }
    }

    val saveCopyToDeviceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri ->
        val out = pendingSafCopyOutput
        pendingSafCopyOutput = null
        if (targetUri != null && out != null) {
            val src = File(out.filePath)
            val copied = runCatching {
                if (!src.exists()) return@runCatching false
                context.contentResolver.openOutputStream(targetUri)?.use { os ->
                    src.inputStream().use { it.copyTo(os) }
                    os.flush()
                    true
                } ?: false
            }.getOrDefault(false)
            if (copied) {
                Toast.makeText(context, "Saved copy to device", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { targetUri ->
        val txt = pendingTextExportContent
        if (targetUri != null && txt != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { os ->
                    os.write(txt.toByteArray(Charsets.UTF_8))
                    os.flush()
                    true
                } ?: false
            }.getOrDefault(false)
            if (ok) {
                pendingTextExportContent = null
                Toast.makeText(context, "Saved .txt", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val saveSingleImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/*"),
    ) { targetUri ->
        val req = pendingSingleImageExport
        pendingSingleImageExport = null
        if (targetUri != null && req != null) {
            val ok = runCatching {
                val src = File(req.first)
                if (!src.exists()) return@runCatching false
                context.contentResolver.openOutputStream(targetUri)?.use { os ->
                    src.inputStream().use { it.copyTo(os) }
                    true
                } ?: false
            }.getOrDefault(false)
            if (ok) {
                Toast.makeText(context, "Saved ${req.second}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val addImagePagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val savedPaths = uris.mapIndexedNotNull { idx, uri ->
                val dest = File(overlayImgDir, "page_img_${System.currentTimeMillis()}_$idx.jpg")
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { out -> input.copyTo(out) }
                    }
                    dest.absolutePath.takeIf { dest.exists() && dest.length() > 0L }
                }.getOrNull()
            }
            if (savedPaths.isNotEmpty()) {
                viewModel.insertImagePages(savedPaths)
            }
        }
    }

    val addImageOverlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val dest = File(overlayImgDir, "img_${System.currentTimeMillis()}.png")
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                }
                dest.exists() && dest.length() > 0L
            }.getOrDefault(false)
            if (copied) {
                viewModel.addImageOrSignatureAnnotation(dest.absolutePath, isSignature = false)
            }
        }
    }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri ->
        if (targetUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    targetUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            val savedStem = resolvePdfDisplayStem(context, targetUri) ?: saveFileNameInput.trim()
            viewModel.saveAllLiveChangesToStream(
                tempDir = context.cacheDir,
                writeToTarget = { tempPdf ->
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        tempPdf.inputStream().use { input -> input.copyTo(out) }
                        out.flush()
                        true
                    } ?: false
                },
                savedStorageUri = targetUri.toString(),
                savedTitle = savedStem,
                addToLibrary = true,
                onSavedSuccess = {
                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

    LaunchedEffect(initialPdfPath) {
        if (!initialPdfPath.isNullOrBlank()) {
            viewModel.openPdf(initialPdfPath)
        }
    }

    // Auto-dismiss saved/status banner after 5 seconds
    LaunchedEffect(state.lastMessage) {
        if (state.lastMessage != null) {
            delay(5_000L)
            viewModel.clearLastMessage()
        }
    }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            copyPdfUriToDir(context, uri, exportDir)?.let { viewModel.openPdf(it) }
        }
    }

    val mergePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        uris.forEach { uri ->
            copyPdfUriToDir(context, uri, exportDir)?.let { viewModel.addPdfToMergeQueue(it) }
        }
    }

    val imagesToPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val savedPaths = uris.mapIndexedNotNull { idx, uri ->
                val dest = File(exportDir, "Img_${System.currentTimeMillis()}_$idx.jpg")
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    dest.absolutePath.takeIf { dest.exists() && dest.length() > 0L }
                }.getOrNull()
            }
            if (savedPaths.isNotEmpty()) {
                viewModel.createPdfFromImages(savedPaths, exportDir)
            }
        }
    }

    val showStudioTools = !isVaultReadOnly && state.activePdfPath != null && !state.isEncryptedLocked && state.loadError == null
    val useToolRail = widthClass != CleanScanWidthClass.COMPACT
    val dockItems = remember(state.isSignedReadOnlyLock, state.isBusy) {
        listOf(
            ExpressiveNavItem(
                id = PdfToolSheet.EDIT.name,
                label = "Edit",
                icon = Icons.Outlined.Edit,
                enabled = !state.isSignedReadOnlyLock && !state.isBusy,
            ),
            ExpressiveNavItem(
                id = PdfToolSheet.ORGANIZE.name,
                label = "Organize",
                icon = Icons.Outlined.GridView,
                enabled = !state.isBusy,
            ),
            ExpressiveNavItem(
                id = PdfToolSheet.PROTECT.name,
                label = "Protect",
                icon = Icons.Outlined.Shield,
                enabled = !state.isSignedReadOnlyLock && !state.isBusy,
            ),
            ExpressiveNavItem(
                id = PdfToolSheet.CONVERT.name,
                label = "Convert",
                icon = Icons.Outlined.Tune,
                enabled = !state.isBusy,
            ),
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        !isVaultReadOnly && event.isCtrlPressed && event.key == Key.Z -> {
                            viewModel.undo()
                            true
                        }
                        !isVaultReadOnly && event.isCtrlPressed && event.key == Key.Y -> {
                            viewModel.redo()
                            true
                        }
                        event.key == Key.DirectionRight || event.key == Key.DirectionDown -> {
                            viewModel.nextPage()
                            true
                        }
                        event.key == Key.DirectionLeft || event.key == Key.DirectionUp -> {
                            viewModel.previousPage()
                            true
                        }
                        event.key == Key.Escape -> {
                            activeSheet = PdfToolSheet.NONE
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            },
        topBar = {
            TopAppBar(
                title = {
                    val displayTitle = vaultTitle ?: state.metadata?.title ?: "PDF"
                    val subtitle = state.metadata?.let { meta ->
                        "$displayTitle · ${FileSizeFormatter.formatBytes(meta.sizeBytes)}"
                    }
                    CleanScanPdfHeaderTitle(subtitle = subtitle)
                },
                actions = {
                    if (isVaultReadOnly) {
                        PrivacyTrustBadge(
                            text = "Vault · View Only",
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    } else if (state.activePdfPath != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 10.dp),
                        ) {
                            ExpressiveMorphingTonalIconButton(
                                onClick = viewModel::undo,
                                enabled = state.canUndo,
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                            }
                            ExpressiveMorphingTonalIconButton(
                                onClick = viewModel::redo,
                                enabled = state.canRedo,
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                            }
                            ExpressiveMorphingIconButton(
                                onClick = {
                                    val base = state.metadata?.title
                                        ?.substringBeforeLast('.')
                                        ?.take(36)
                                        ?.ifBlank { "CleanScan_Document" }
                                        ?: "CleanScan_Document"
                                    saveFileNameInput = "${base}_Edited"
                                    showSaveDialog = true
                                },
                                enabled = state.canSave,
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = "Save Copy")
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (showStudioTools && !useToolRail) {
                ExpressiveFloatingToolDock(
                    items = dockItems,
                    onSelect = { item ->
                        activeSheet = PdfToolSheet.valueOf(item.id)
                    },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.isBusy) {
                ExpressiveWavyLinearIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.loadError != null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(52.dp),
                            )
                            Text("Unable to Open PDF", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = state.loadError ?: "The file appears to be empty or corrupted.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ExpressivePrimaryButton(
                                text = "Choose Another File",
                                onClick = {
                                    viewModel.clearLoadError()
                                    openPdfLauncher.launch(arrayOf("application/pdf"))
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else if (state.isEncryptedLocked) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp),
                            )
                            Text("Password-Protected PDF", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Enter the password to unlock and view this PDF offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = lockedPdfPasswordInput,
                                onValueChange = { lockedPdfPasswordInput = it },
                                label = { Text("PDF Password") },
                                isError = state.passwordError != null,
                                supportingText = state.passwordError?.let { err -> { Text(err) } },
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ExpressivePrimaryButton(
                                text = "Unlock PDF",
                                onClick = {
                                    viewModel.unlockLockedPdfInSession(lockedPdfPasswordInput, exportDir)
                                },
                                enabled = lockedPdfPasswordInput.isNotBlank() && !state.isBusy,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showStudioTools && useToolRail) {
                        ExpressiveFloatingToolRail(
                            items = dockItems,
                            onSelect = { item ->
                                activeSheet = PdfToolSheet.valueOf(item.id)
                            },
                        )
                    }
                    PdfCanvasPane(
                        state = state,
                        onPrevPage = viewModel::previousPage,
                        onNextPage = viewModel::nextPage,
                        onEditSignedCopy = { viewModel.editCopyOfSignedPdf(exportDir) },
                        onOpenLinkUri = { uriStr -> openExternalLink(context, uriStr) },
                        onOpenPicker = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                        onImagesToPdf = {
                            imagesToPdfPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onOpenOutput = { outPath -> viewModel.openPdf(outPath) },
                        onShareOutput = { outPath -> sharePdfFile(context, outPath) },
                        onAddRedactionBox = viewModel::addRedactionBoxToCurrentPage,
                        onSelectRedactionBox = viewModel::selectRedactionBox,
                        onUpdateRedactionBox = { id, bounds, rot, mode ->
                            viewModel.updateRedactionBox(id, bounds, rot, mode, recordUndo = true)
                        },
                        onDeleteRedactionBox = viewModel::deleteRedactionBox,
                        onRedactWords = viewModel::redactSelectedWords,
                        onClearPageRedactions = viewModel::clearCurrentPageRedactions,
                        onExitRedactMode = { viewModel.setRedactToolMode(PdfRedactToolMode.NONE) },
                        onSelectAnnotation = viewModel::selectAnnotation,
                        onEditTextAnnotation = { id -> editingTextAnnotationId = id },
                        onMoveAnnotationBounds = { id, bounds ->
                            if (state.currentPageOverlay.texts.any { it.id == id }) {
                                viewModel.updateTextAnnotation(id = id, bounds = bounds)
                            } else if (state.currentPageOverlay.images.any { it.id == id }) {
                                viewModel.updateImageAnnotationBounds(id = id, bounds = bounds)
                            } else if (state.currentPageOverlay.shapes.any { it.id == id }) {
                                viewModel.updateShapeAnnotation(id = id, bounds = bounds)
                            }
                        },
                        onDeleteAnnotation = viewModel::deleteAnnotation,
                        onAddFreehandStroke = viewModel::addFreehandStroke,
                        onSetFreehandStyle = viewModel::setFreehandStyle,
                        onClearFreehandStrokes = viewModel::clearCurrentPageStrokes,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }

    // --- 4 GROUPED ZERO-CLUTTER SHEETS (skipPartiallyExpanded = true) ---

    if (activeSheet != PdfToolSheet.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PdfToolSheet.NONE },
            sheetState = sheetState,
        ) {
            when (activeSheet) {
                PdfToolSheet.EDIT -> EditPdfSheetContent(
                    state = state,
                    onAddTextClick = {
                        activeSheet = PdfToolSheet.NONE
                        showAddTextDialog = true
                    },
                    onAddImageClick = {
                        activeSheet = PdfToolSheet.NONE
                        addImageOverlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onAddShapeClick = {
                        activeSheet = PdfToolSheet.NONE
                        showAddShapeDialog = true
                    },
                    onStartFreehand = {
                        activeSheet = PdfToolSheet.NONE
                        viewModel.setRedactToolMode(PdfRedactToolMode.FREEHAND_DRAW)
                    },
                    onSignPdfClick = {
                        activeSheet = PdfToolSheet.NONE
                        showSignaturePad = true
                    },
                    onApplyCrop = { crop, applyAll, recordUndo ->
                        viewModel.setCropRect(crop, applyAll, recordUndo)
                        activeSheet = PdfToolSheet.NONE
                    },
                )
                PdfToolSheet.ORGANIZE -> OrganizeGroupedSheetContent(
                    state = state,
                    onGoToPage = {
                        viewModel.goToPage(it)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onMoveUp = viewModel::movePageUp,
                    onMoveDown = viewModel::movePageDown,
                    onRotateCcw = viewModel::rotatePageCcw,
                    onRotateCw = viewModel::rotatePageCw,
                    onDuplicate = viewModel::duplicatePage,
                    onRemoveByUid = viewModel::requestDeletePageWithAnimation,
                    onInsertBlank = viewModel::insertBlankPage,
                    onInsertFromImage = {
                        activeSheet = PdfToolSheet.NONE
                        addImagePagePicker.launch(arrayOf("image/*"))
                    },
                    onResetPages = viewModel::resetOrganizerPages,
                    onSplitRangeGroups = { expr, separate ->
                        viewModel.splitByRangeGroups(expr, separate, exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onSplitEveryN = { n ->
                        viewModel.splitEveryNPages(n, exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onExtractCurrentPage = {
                        viewModel.extractCurrentPage(exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onAddMergePdf = { mergePdfPicker.launch(arrayOf("application/pdf")) },
                    onMoveMergeUp = viewModel::moveMergeItemUp,
                    onRemoveMerge = viewModel::removePdfFromMergeQueue,
                    onExecuteMerge = {
                        viewModel.executeMerge(exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                )
                PdfToolSheet.PROTECT -> ProtectGroupedSheetContent(
                    state = state,
                    onRedactionModeChange = viewModel::setRedactionMode,
                    onStartSelectTextRedact = {
                        viewModel.setRedactToolMode(PdfRedactToolMode.SELECT_TEXT)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onStartDrawRedact = {
                        viewModel.setRedactToolMode(PdfRedactToolMode.DRAW_BOX)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onClearPageRedactions = viewModel::clearCurrentPageRedactions,
                    onWatermarkEnabled = viewModel::setFlattenWatermarkEnabled,
                    onWatermarkText = viewModel::setFlattenWatermarkText,
                    onStampChange = viewModel::setFlattenStamp,
                    onPageNumbersChange = viewModel::setFlattenAddPageNumbers,
                    onApplyFlatten = {
                        viewModel.applyFlattenLivePreview()
                        activeSheet = PdfToolSheet.NONE
                    },
                    onScrubMetadata = {
                        viewModel.scrubMetadataCopy(exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onLockWithPassword = { pwd ->
                        viewModel.lockCurrentPdfWithPassword(pwd, exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onSaveUnlockedCopy = {
                        viewModel.savePermanentlyUnlockedCopy(exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                )
                PdfToolSheet.CONVERT -> ConvertGroupedSheetContent(
                    state = state,
                    vaultEnabled = vaultEnabled,
                    onCompressEnabledChange = viewModel::setCompressEnabled,
                    onTargetKbChange = viewModel::setTargetCompressKb,
                    onGrayscaleChange = viewModel::setCompressGrayscale,
                    onUpscaleEnabledChange = viewModel::setUpscaleEnabled,
                    onUpscaleFactorChange = viewModel::setUpscaleFactor,
                    onCompress = {
                        activeSheet = PdfToolSheet.NONE
                        viewModel.stageOptimizeToCache(context.cacheDir) { tempPath, suggestedName, bytes, pages, dialogTitle ->
                            optimizeFileNameInput = suggestedName
                            pendingStagedOptimize = StagedOptimizeResult(
                                tempPath = tempPath,
                                suggestedName = suggestedName,
                                sizeBytes = bytes,
                                pageCount = pages,
                                dialogTitle = dialogTitle,
                            )
                        }
                    },
                    onConvertToPdfA = {
                        viewModel.convertCurrentPdfToPdfA(exportDir)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onMakeOcrReadableChange = viewModel::setMakeOcrReadable,
                    onExportTextTxt = {
                        activeSheet = PdfToolSheet.NONE
                        viewModel.extractAllPagesTextForExport { extracted ->
                            pendingTextExportContent = extracted
                            showTextExportDialog = true
                        }
                    },
                    onExportToImages = { format ->
                        viewModel.exportPdfToImages(exportDir, format)
                        activeSheet = PdfToolSheet.NONE
                    },
                    onReadingModeChange = viewModel::setReadingMode,
                    onOpenAnotherPdf = {
                        activeSheet = PdfToolSheet.NONE
                        openPdfLauncher.launch(arrayOf("application/pdf"))
                    },
                    onAddToVault = {
                        val vaultDir = File(context.noBackupFilesDir, "vault").apply { mkdirs() }
                        viewModel.addCurrentPdfToVault(
                            vaultDir = vaultDir,
                            tempDir = context.cacheDir,
                            onVaulted = {
                                Toast.makeText(context, "Added to Vault", Toast.LENGTH_SHORT).show()
                            },
                        )
                        activeSheet = PdfToolSheet.NONE
                    },
                )
                PdfToolSheet.NONE -> Unit
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showAddTextDialog) {
        AddOrEditTextDialog(
            onDismiss = { showAddTextDialog = false },
            onConfirm = { txt, sz, col, ff ->
                viewModel.addTextAnnotation(txt, sz, col, ff)
                showAddTextDialog = false
            },
        )
    }

    editingTextAnnotationId?.let { editId ->
        val existing = state.currentPageOverlay.texts.firstOrNull { it.id == editId }
        if (existing != null) {
            AddOrEditTextDialog(
                initialText = existing.text,
                initialSizeSp = existing.fontSizeSp,
                initialColorArgb = existing.colorArgb,
                initialFont = existing.fontFamily,
                isEditing = true,
                onDismiss = { editingTextAnnotationId = null },
                onConfirm = { txt, sz, col, ff ->
                    viewModel.updateTextAnnotation(id = editId, text = txt, fontSizeSp = sz, colorArgb = col, fontFamily = ff)
                    editingTextAnnotationId = null
                },
            )
        }
    }

    if (showAddShapeDialog) {
        AddShapeDialog(
            onDismiss = { showAddShapeDialog = false },
            onConfirm = { kind, col, stroke ->
                viewModel.addShapeAnnotation(kind, col, stroke)
                showAddShapeDialog = false
            },
        )
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            outputDir = sigDir,
            pageCount = state.livePageCount,
            presets = signaturePresets,
            onSavePreset = viewModel::saveSignaturePreset,
            onLoadPreset = viewModel::loadSignaturePresetPngBytes,
            onDeletePreset = viewModel::deleteSignaturePreset,
            onDismiss = { showSignaturePad = false },
            onSignatureSaved = { pngPath, applyAll ->
                viewModel.addImageOrSignatureAnnotation(
                    imagePath = pngPath,
                    isSignature = true,
                    applyToAllPages = applyAll,
                )
                showSignaturePad = false
            },
        )
    }

    // Result & Continuation Sheet for Split, Merge, Compress, Lock, Unlock, PDF/A & Scrub Metadata
    state.operationResult?.let { opResult ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissOperationResult,
            sheetState = sheetState,
        ) {
            OperationResultContinuationSheet(
                result = opResult,
                onOpenOutput = { outPath ->
                    viewModel.dismissOperationResult()
                    viewModel.openPdf(outPath)
                },
                onSaveCopyToDevice = { out ->
                    pendingSafCopyOutput = out
                    saveCopyToDeviceLauncher.launch(out.fileName)
                },
                onShareOutput = { outPath -> sharePdfFile(context, outPath) },
                onDone = viewModel::dismissOperationResult,
            )
        }
    }

    // Dirty-State Back Confirmation Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard unsaved changes?") },
            text = { Text("You have unsaved edits on this PDF. Save a copy first or discard your changes.") },
            dismissButton = null,
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExpressiveMorphingTonalButton(
                        onClick = { showDiscardDialog = false },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Cancel", maxLines = 1) }
                    ExpressiveMorphingButton(
                        onClick = {
                            showDiscardDialog = false
                            viewModel.resetAllEdits()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Discard", maxLines = 1) }
                    ExpressiveMorphingButton(
                        onClick = {
                            showDiscardDialog = false
                            val base = state.metadata?.title?.substringBeforeLast('.')?.take(36)?.ifBlank { "CleanScan_Document" } ?: "CleanScan_Document"
                            saveFileNameInput = "${base}_Edited"
                            showSaveDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Save", maxLines = 1) }
                }
            },
        )
    }

    // Separate Save Flow for Extracted Text (.txt)
    if (showTextExportDialog && pendingTextExportContent != null) {
        val defaultStem = state.metadata?.title
            ?.replace(Regex("""[^\w\- ]"""), "_")
            ?.trim()
            ?.take(32)
            ?.ifBlank { "CleanScan_Text" }
            ?: "CleanScan_Text"
        TextExportSaveDialog(
            initialFileName = defaultStem,
            extractedText = pendingTextExportContent.orEmpty(),
            onDismiss = {
                showTextExportDialog = false
                pendingTextExportContent = null
            },
            onSaveToDevice = { fileName ->
                showTextExportDialog = false
                exportTextLauncher.launch(fileName)
            },
            onShareText = { fileName ->
                val txt = pendingTextExportContent.orEmpty()
                showTextExportDialog = false
                pendingTextExportContent = null
                runCatching {
                    val f = File(context.cacheDir, fileName)
                    f.writeText(txt, Charsets.UTF_8)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Text File"))
                }
            },
        )
    }

    // Separate Save Flow for Exported Images (PNG / JPG / JPEG)
    state.imageExportResult?.let { imgRes ->
        val imgSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissImageExportResult() },
            sheetState = imgSheetState,
        ) {
            ImageExportSaveSheet(
                result = imgRes,
                onSaveAllToGallery = {
                    val savedCount = saveImagesToMediaStoreGallery(
                        context = context,
                        filePaths = imgRes.filePaths,
                        mimeType = imgRes.format.mimeType,
                    )
                    Toast.makeText(
                        context,
                        if (savedCount > 0) "Saved $savedCount ${imgRes.format.label}(s) to Pictures/CleanScan" else "Could not save images",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onSaveSingleToDevice = { path, fileName, mimeType ->
                    pendingSingleImageExport = Triple(path, fileName, mimeType)
                    saveSingleImageLauncher.launch(fileName)
                },
                onShareAll = {
                    shareMultipleImageFiles(context, imgRes.filePaths, imgRes.format.mimeType)
                },
                onDismiss = { viewModel.dismissImageExportResult() },
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Save Optimized / Upscaled PDF Filename Dialog -> launches Android Scoped Storage folder picker
    pendingStagedOptimize?.let { staged ->
        AlertDialog(
            onDismissRequest = {
                runCatching { File(staged.tempPath).delete() }
                pendingStagedOptimize = null
            },
            title = { Text(staged.dialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrivacyTrustBadge(
                        text = "Ready · ${staged.pageCount}p · ${FileSizeFormatter.formatBytes(staged.sizeBytes)}",
                    )
                    Text(
                        text = "Confirm or edit the file name, then pick a destination folder to save.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = optimizeFileNameInput,
                        onValueChange = { optimizeFileNameInput = it },
                        label = { Text("File name") },
                        suffix = { Text(".pdf") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = null,
            confirmButton = {
                ExpressiveDialogActionRow(
                    dismissText = "Cancel",
                    onDismiss = {
                        runCatching { File(staged.tempPath).delete() }
                        pendingStagedOptimize = null
                    },
                    confirmText = "Save",
                    onConfirm = {
                        val stem = optimizeFileNameInput
                            .replace(Regex("""[^\w\- ]"""), "_")
                            .trim()
                            .ifBlank { staged.suggestedName }
                        saveStagedOptimizeLauncher.launch("$stem.pdf")
                    },
                    confirmEnabled = optimizeFileNameInput.isNotBlank(),
                )
            },
        )
    }

    // Save PDF Filename Confirmation Dialog -> launches Android Scoped Storage folder picker
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Confirm or edit the file name, then pick a destination folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = saveFileNameInput,
                        onValueChange = { saveFileNameInput = it },
                        label = { Text("File name") },
                        suffix = { Text(".pdf") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = null,
            confirmButton = {
                ExpressiveDialogActionRow(
                    dismissText = "Cancel",
                    onDismiss = { showSaveDialog = false },
                    confirmText = "Save",
                    onConfirm = {
                        val stem = saveFileNameInput
                            .replace(Regex("""[^\w\- ]"""), "_")
                            .trim()
                            .ifBlank { "CleanScan_Document" }
                        showSaveDialog = false
                        saveDocumentLauncher.launch("$stem.pdf")
                    },
                    confirmEnabled = saveFileNameInput.isNotBlank(),
                )
            },
        )
    }
}

@Composable
private fun LabeledPdfAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.defaultMinSize(minHeight = 52.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private enum class CanvasDragOp {
    NONE,
    SELECT_START_HANDLE,
    SELECT_END_HANDLE,
    MOVE_BOX,
    RESIZE_TL,
    RESIZE_TR,
    RESIZE_BL,
    RESIZE_BR,
    DRAW_NEW_BOX,
    MOVE_ANNOTATION,
    RESIZE_ANN_BR,
    FREEHAND_INK,
}

private fun findNearestWordIndex(
    words: List<OcrElement>,
    nx: Float,
    ny: Float,
    maxDist: Float = 0.08f,
): Int? {
    if (words.isEmpty()) return null
    val exact = words.indexOfFirst { w ->
        nx in (w.bounds.left - 0.012f)..(w.bounds.right + 0.012f) &&
            ny in (w.bounds.top - 0.012f)..(w.bounds.bottom + 0.012f)
    }
    if (exact >= 0) return exact
    var bestIdx = -1
    var bestDist = maxDist
    words.forEachIndexed { idx, w ->
        val cx = (w.bounds.left + w.bounds.right) / 2f
        val cy = (w.bounds.top + w.bounds.bottom) / 2f
        val d = kotlin.math.hypot((nx - cx).toDouble(), (ny - cy).toDouble()).toFloat()
        if (d < bestDist) {
            bestDist = d
            bestIdx = idx
        }
    }
    return bestIdx.takeIf { it >= 0 }
}

private fun hitTestRedactionBox(boxes: List<RedactionBox>, nx: Float, ny: Float): RedactionBox? {
    return boxes.lastOrNull { box ->
        val cx = (box.bounds.left + box.bounds.right) / 2f
        val cy = (box.bounds.top + box.bounds.bottom) / 2f
        val rad = Math.toRadians(-box.rotationDegrees.toDouble())
        val dx = nx - cx
        val dy = ny - cy
        val rx = (dx * kotlin.math.cos(rad) - dy * kotlin.math.sin(rad)).toFloat() + cx
        val ry = (dx * kotlin.math.sin(rad) + dy * kotlin.math.cos(rad)).toFloat() + cy
        rx in (box.bounds.left - 0.015f)..(box.bounds.right + 0.015f) &&
            ry in (box.bounds.top - 0.015f)..(box.bounds.bottom + 0.015f)
    }
}

/**
 * Silky-smooth interactive PDF canvas:
 * Direct on-canvas text selection with draggable handles + floating Copy/Select All/Redact/Share bar,
 * interactive drawn redaction shapes (drag, resize, rotate, delete, style toggle),
 * pinch-zoom (1x..4x), clamped pan, double-tap zoom, and swipe page navigation.
 */
@Composable
private fun PdfCanvasPane(
    state: PdfStudioUiState,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onEditSignedCopy: () -> Unit,
    onOpenLinkUri: (String) -> Unit,
    onOpenPicker: () -> Unit,
    onImagesToPdf: () -> Unit,
    onOpenOutput: (String) -> Unit,
    onShareOutput: (String) -> Unit,
    onAddRedactionBox: (NormalizedRect) -> Unit,
    onSelectRedactionBox: (String?) -> Unit,
    onUpdateRedactionBox: (String, NormalizedRect?, Float?, RedactionMode?) -> Unit,
    onDeleteRedactionBox: (String) -> Unit,
    onRedactWords: (List<OcrElement>) -> Unit,
    onClearPageRedactions: () -> Unit,
    onExitRedactMode: () -> Unit,
    onSelectAnnotation: (String?) -> Unit = {},
    onEditTextAnnotation: (String) -> Unit = {},
    onMoveAnnotationBounds: (String, NormalizedRect) -> Unit = { _, _ -> },
    onDeleteAnnotation: (String) -> Unit = {},
    onAddFreehandStroke: (List<NormalizedPoint>) -> Unit = {},
    onSetFreehandStyle: (Long, Float) -> Unit = { _, _ -> },
    onClearFreehandStrokes: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = LocalCleanScanColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    var scale by remember(state.activePdfPath, state.currentPageIndex) { mutableFloatStateOf(1f) }
    var panOffset by remember(state.activePdfPath, state.currentPageIndex) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var swipeAccumulator by remember(state.currentPageIndex) { mutableFloatStateOf(0f) }

    // Direct on-canvas word selection state (NO popup dialog!)
    var selectedWordRange by remember(state.activePdfPath, state.currentPageIndex) { mutableStateOf<IntRange?>(null) }

    // Interactive redaction & Edit PDF drag/resize/draw state
    var dragOp by remember(state.currentPageIndex) { mutableStateOf(CanvasDragOp.NONE) }
    var dragStart by remember(state.currentPageIndex) { mutableStateOf<Offset?>(null) }
    var dragEnd by remember(state.currentPageIndex) { mutableStateOf<Offset?>(null) }
    var liveBoxEdit by remember(state.currentPageIndex) { mutableStateOf<Pair<String, NormalizedRect>?>(null) }
    var liveAnnEdit by remember(state.currentPageIndex) { mutableStateOf<Pair<String, NormalizedRect>?>(null) }
    var liveFreehandPoints by remember(state.currentPageIndex) { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var initialDragBounds by remember(state.currentPageIndex) { mutableStateOf<NormalizedRect?>(null) }
    var dragOriginNorm by remember(state.currentPageIndex) { mutableStateOf<Offset?>(null) }

    // Decoded overlay image/signature cache
    val decodedOverlayImages = remember { mutableStateMapOf<String, ImageBitmap>() }
    LaunchedEffect(state.currentPageOverlay.images) {
        state.currentPageOverlay.images.forEach { img ->
            if (img.imagePath !in decodedOverlayImages) {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching { BitmapFactory.decodeFile(img.imagePath)?.asImageBitmap() }.getOrNull()
                }
                if (bmp != null) decodedOverlayImages[img.imagePath] = bmp
            }
        }
    }

    val isCanvasGestureLocked = state.redactToolMode != PdfRedactToolMode.NONE ||
        selectedWordRange != null ||
        state.selectedRedactionBoxId != null ||
        state.selectedAnnotationId != null

    // Decoded ImageBitmap cache for imported image pages (keyed by imagePath to rotation)
    val decodedImagePageBitmaps = remember(state.activePdfPath) {
        mutableStateMapOf<Pair<String, Int>, ImageBitmap>()
    }
    val activeImagePages = remember(state.organizerPages) {
        state.organizerPages
            .mapNotNull { item ->
                val p = item.imagePath ?: return@mapNotNull null
                p to (((item.rotationDegrees % 360) + 360) % 360)
            }
            .distinct()
    }
    LaunchedEffect(activeImagePages) {
        activeImagePages.forEach { key ->
            if (key !in decodedImagePageBitmaps) {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = BitmapFactory.decodeFile(key.first) ?: return@runCatching null
                        if (key.second == 0) {
                            raw.asImageBitmap()
                        } else {
                            val m = android.graphics.Matrix().apply { postRotate(key.second.toFloat()) }
                            val rot = android.graphics.Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                            if (rot !== raw) raw.recycle()
                            rot.asImageBitmap()
                        }
                    }.getOrNull()
                }
                if (bmp != null) decodedImagePageBitmaps[key] = bmp
            }
        }
    }

    // Decoded ImageBitmap cache keyed by (sourcePageIndex, normalizedRotation) so 90°/270° rotation
    // transforms the actual bitmap dimensions and NEVER clips page content off-screen!
    val decodedBitmaps = remember(state.activePdfPath, state.readingMode) {
        mutableStateMapOf<Pair<Int, Int>, ImageBitmap>()
    }
    val activeRotations = remember(state.organizerPages) {
        state.organizerPages
            .filter { it.sourcePageIndex >= 0 }
            .map { it.sourcePageIndex to (((it.rotationDegrees % 360) + 360) % 360) }
            .distinct()
    }
    LaunchedEffect(state.pagePreviewsBySourceIndex, activeRotations) {
        activeRotations.forEach { key ->
            val (srcIdx, rot) = key
            val bytes = state.pagePreviewsBySourceIndex[srcIdx] ?: return@forEach
            if (key !in decodedBitmaps) {
                val bmp = withContext(Dispatchers.Default) {
                    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                    if (rot == 0) {
                        raw.asImageBitmap()
                    } else {
                        val matrix = android.graphics.Matrix().apply { postRotate(rot.toFloat()) }
                        val rotated = android.graphics.Bitmap.createBitmap(
                            raw,
                            0,
                            0,
                            raw.width,
                            raw.height,
                            matrix,
                            true,
                        )
                        if (rotated !== raw) raw.recycle()
                        rotated.asImageBitmap()
                    }
                }
                if (bmp != null) decodedBitmaps[key] = bmp
            }
        }
    }

    val canvasBg = when (state.readingMode) {
        ReadingMode.LIGHT -> MaterialTheme.colorScheme.surfaceContainerLow
        ReadingMode.SEPIA -> Color(0xFFF4ECD8)
        ReadingMode.NIGHT_INVERT -> Color(0xFF141817)
    }

    fun clampOffset(raw: Offset, currentScale: Float): Offset {
        if (currentScale <= 1.01f) return Offset.Zero
        val maxX = (containerSize.width * (currentScale - 1f)) / 2f
        val maxY = (containerSize.height * (currentScale - 1f)) / 2f
        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
    }

    Column(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.isSignedReadOnlyLock) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = semantic.cautionContainer,
                contentColor = semantic.onCautionContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CautionSignedBadge()
                        Text(
                            text = "Digitally signed PDF — editing creates an unsigned copy; original stays untouched.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    FilledTonalButton(
                        onClick = onEditSignedCopy,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Edit Copy")
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.lastMessage != null,
            enter = fadeIn(tween(220)) + expandVertically(),
            exit = fadeOut(tween(300)) + shrinkVertically(),
        ) {
            state.lastMessage?.let { msg ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = msg,
                            style = CleanScanMonoMetricStyle,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        state.lastOutputPdfPath?.let { outPath ->
                            Row {
                                TextButton(onClick = { onOpenOutput(outPath) }) { Text("Open") }
                                TextButton(onClick = { onShareOutput(outPath) }) { Text("Share") }
                            }
                        }
                    }
                }
            }
        }

        if (state.redactToolMode != PdfRedactToolMode.NONE) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val styleLabel = if (state.selectedRedactionMode == RedactionMode.SOLID_MASK) "Solid" else "Mosaic"
                    val prompt = when (state.redactToolMode) {
                        PdfRedactToolMode.SELECT_TEXT -> "$styleLabel · Tap word to redact"
                        PdfRedactToolMode.DRAW_BOX -> "$styleLabel · Drag to draw mask"
                        PdfRedactToolMode.FREEHAND_DRAW -> "Freehand Draw · Drag on page"
                        PdfRedactToolMode.NONE -> ""
                    }
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.redactToolMode == PdfRedactToolMode.FREEHAND_DRAW) {
                            ColorSwatchRow(
                                colors = listOf(0xFF111111L, 0xFF006A60L, 0xFFD32F2FL, 0xFF1565C0L),
                                selectedArgb = state.freehandColorArgb,
                                onSelect = { onSetFreehandStyle(it, state.freehandStrokePx) },
                            )
                            if (state.currentPageOverlay.strokes.isNotEmpty()) {
                                TextButton(onClick = onClearFreehandStrokes) { Text("Clear") }
                            }
                        } else if (state.currentPageRedactionBoxes.isNotEmpty()) {
                            TextButton(onClick = onClearPageRedactions) { Text("Clear") }
                        }
                        TextButton(
                            onClick = {
                                selectedWordRange = null
                                onExitRedactMode()
                            },
                        ) { Text("Done") }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(MaterialTheme.shapes.large)
                .background(canvasBg)
                .onSizeChanged { containerSize = it }
                .pointerInput(state.activePdfPath, state.currentPageIndex, isCanvasGestureLocked) {
                    if (!isCanvasGestureLocked) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1.05f) {
                                panOffset = clampOffset(panOffset + pan, nextScale)
                            } else {
                                panOffset = Offset.Zero
                            }
                        }
                    }
                }
                .pointerInput(state.activePdfPath, state.currentPageIndex, isCanvasGestureLocked) {
                    if (!isCanvasGestureLocked) {
                        detectHorizontalDragGestures(
                            onDragStart = { swipeAccumulator = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (scale <= 1.05f) {
                                    swipeAccumulator += dragAmount
                                }
                            },
                            onDragEnd = {
                                if (scale <= 1.05f) {
                                    if (swipeAccumulator < -110f) {
                                        onNextPage()
                                    } else if (swipeAccumulator > 110f) {
                                        onPrevPage()
                                    }
                                }
                                swipeAccumulator = 0f
                            },
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val meta = state.metadata
            if (meta == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    CleanScanPdfAppIcon(size = 76.dp)
                    Text("CleanScan PDF Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Open any PDF offline to read, zoom, select text, tap links, organize pages, merge, split, compress, or flatten.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ExpressivePrimaryButton(
                        text = "Open PDF Document",
                        onClick = onOpenPicker,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FilledTonalButton(
                        onClick = onImagesToPdf,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create PDF from Images")
                    }
                }
            } else {
                // Keyed STRICTLY on currentPageIndex -> single silky-smooth slide with ZERO double-animation glitch!
                AnimatedContent(
                    targetState = state.currentPageIndex,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(240)) { dir * it / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(200)) { -dir * it / 3 } + fadeOut(tween(160)))
                    },
                    label = "pdf_page_slide_clean",
                ) { pageIdx ->
                    val pageItem = state.organizerPages.getOrNull(pageIdx)
                    val isBlank = pageItem?.sourcePageIndex == -1
                    val srcIdx = pageItem?.sourcePageIndex ?: -1
                    val rotation = ((pageItem?.rotationDegrees ?: 0) % 360 + 360) % 360
                    val bmp = when {
                        !pageItem?.imagePath.isNullOrBlank() ->
                            decodedImagePageBitmaps[pageItem!!.imagePath!! to rotation]
                                ?: decodedImagePageBitmaps[pageItem.imagePath!! to 0]
                        srcIdx >= 0 -> decodedBitmaps[srcIdx to rotation] ?: decodedBitmaps[srcIdx to 0]
                        else -> null
                    }
                    val links = if (srcIdx >= 0) state.pageLinksBySourceIndex[srcIdx].orEmpty() else emptyList()

                    val grayFilter = remember(state.compressGrayscale) {
                        if (state.compressGrayscale) {
                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                        } else {
                            null
                        }
                    }

                    val pageWords = if (srcIdx >= 0) state.pageWordsBySourceIndex[srcIdx].orEmpty() else emptyList()
                    val pageRedactionBoxes = pageItem?.uid?.let { state.redactionBoxesByPageUid[it] }.orEmpty()

                    // WYSIWYG overlay builder placed strictly inside the exact clipped PDF page bounds
                    val pageOverlays: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {
                        // 0A. Direct On-Canvas Text Selection Highlight + Draggable Teardrop Handles
                        val selRange = selectedWordRange
                        if (selRange != null && pageWords.isNotEmpty()) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val startIdx = selRange.first.coerceIn(0, pageWords.lastIndex)
                                val endIdx = selRange.last.coerceIn(startIdx, pageWords.lastIndex)
                                for (idx in startIdx..endIdx) {
                                    val w = pageWords[idx]
                                    val lx = w.bounds.left * size.width
                                    val ty = w.bounds.top * size.height
                                    val bw = (w.bounds.right - w.bounds.left) * size.width
                                    val bh = (w.bounds.bottom - w.bounds.top) * size.height
                                    drawRect(
                                        color = primaryColor.copy(alpha = 0.32f),
                                        topLeft = Offset(lx, ty),
                                        size = Size(bw, bh),
                                    )
                                }
                                val firstWord = pageWords[startIdx]
                                val lastWord = pageWords[endIdx]
                                val startHandle = Offset(firstWord.bounds.left * size.width, firstWord.bounds.bottom * size.height + 10f)
                                val endHandle = Offset(lastWord.bounds.right * size.width, lastWord.bounds.bottom * size.height + 10f)
                                drawCircle(color = primaryColor, radius = 14f, center = startHandle)
                                drawCircle(color = Color.White, radius = 5f, center = startHandle)
                                drawCircle(color = primaryColor, radius = 14f, center = endHandle)
                                drawCircle(color = Color.White, radius = 5f, center = endHandle)
                            }
                        }

                        // 0B. Live Irreversible Redaction Masks (with Rotation, Selection Border & 4 Corner Resize Handles)
                        if (pageRedactionBoxes.isNotEmpty() || (dragOp == CanvasDragOp.DRAW_NEW_BOX && dragStart != null && dragEnd != null)) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds(),
                            ) {
                                pageRedactionBoxes.forEach { box ->
                                    val effectiveBounds = if (liveBoxEdit?.first == box.id) {
                                        liveBoxEdit!!.second
                                    } else {
                                        box.bounds
                                    }
                                    val bx = effectiveBounds.left * size.width
                                    val by = effectiveBounds.top * size.height
                                    val bw = (effectiveBounds.right - effectiveBounds.left) * size.width
                                    val bh = (effectiveBounds.bottom - effectiveBounds.top) * size.height
                                    val cx = bx + bw / 2f
                                    val cy = by + bh / 2f

                                    withTransform({
                                        if (box.rotationDegrees != 0f) {
                                            rotate(degrees = box.rotationDegrees, pivot = Offset(cx, cy))
                                        }
                                    }) {
                                        if (box.mode == RedactionMode.SOLID_MASK) {
                                            drawRect(
                                                color = semantic.redactBlack,
                                                topLeft = Offset(bx, by),
                                                size = Size(bw, bh),
                                            )
                                        } else {
                                            val cell = 14f
                                            var curY = by
                                            var row = 0
                                            while (curY < by + bh) {
                                                var curX = bx
                                                var col = 0
                                                while (curX < bx + bw) {
                                                    val cw = minOf(cell, bx + bw - curX)
                                                    val ch = minOf(cell, by + bh - curY)
                                                    drawRect(
                                                        color = if ((row + col) % 2 == 0) Color(0xFF2B3432) else Color(0xFF5A6764),
                                                        topLeft = Offset(curX, curY),
                                                        size = Size(cw, ch),
                                                    )
                                                    curX += cell
                                                    col++
                                                }
                                                curY += cell
                                                row++
                                            }
                                        }

                                        if (box.id == state.selectedRedactionBoxId) {
                                            drawRect(
                                                color = primaryColor,
                                                topLeft = Offset(bx, by),
                                                size = Size(bw, bh),
                                                style = Stroke(width = 4f),
                                            )
                                            val corners = listOf(
                                                Offset(bx, by),
                                                Offset(bx + bw, by),
                                                Offset(bx, by + bh),
                                                Offset(bx + bw, by + bh),
                                            )
                                            corners.forEach { corner ->
                                                drawCircle(color = Color.White, radius = 12f, center = corner)
                                                drawCircle(color = primaryColor, radius = 12f, center = corner, style = Stroke(width = 4f))
                                            }
                                        }
                                    }
                                }

                                if (dragOp == CanvasDragOp.DRAW_NEW_BOX) {
                                    val s = dragStart
                                    val e = dragEnd
                                    if (s != null && e != null) {
                                        drawRect(
                                            color = semantic.redactBlack.copy(alpha = 0.55f),
                                            topLeft = Offset(minOf(s.x, e.x), minOf(s.y, e.y)),
                                            size = Size(kotlin.math.abs(e.x - s.x), kotlin.math.abs(e.y - s.y)),
                                        )
                                    }
                                }
                            }
                        }

                        // 1. Pixel-exact Repeating Diagonal Watermark matching AndroidPdfEngine.drawTiledWatermark 1:1
                        if (state.flattenWatermarkEnabled && state.flattenWatermarkText.isNotBlank()) {
                            val wmText = state.flattenWatermarkText.trim()
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds(),
                            ) {
                                drawIntoCanvas { canvas ->
                                    val nativeCanvas = canvas.nativeCanvas
                                    val w = size.width
                                    val h = size.height
                                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                        color = android.graphics.Color.argb(72, 0, 106, 96)
                                        textSize = (minOf(w, h) * 0.042f).coerceAtLeast(18f)
                                        isFakeBoldText = true
                                    }
                                    val stepX = maxOf(paint.measureText(wmText) + w * 0.14f, w * 0.28f)
                                    val stepY = maxOf(paint.textSize * 4.5f, h * 0.25f)
                                    nativeCanvas.save()
                                    nativeCanvas.rotate(-28f, w / 2f, h / 2f)
                                    var y = -h
                                    while (y < h * 2f) {
                                        var x = -w
                                        while (x < w * 2f) {
                                            nativeCanvas.drawText(wmText, x, y, paint)
                                            x += stepX
                                        }
                                        y += stepY
                                    }
                                    nativeCanvas.restore()
                                }
                            }
                        }

                        // 2. Live Corner Stamp (exact top-right tilted stamp inside page bounds)
                        if (state.flattenStamp.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp)
                                    .graphicsLayer(rotationZ = -8f)
                                    .border(BorderStroke(2.dp, Color(0xD7B84426)), MaterialTheme.shapes.extraSmall)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = state.flattenStamp,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xD7B84426),
                                )
                            }
                        }

                        // 3. Live Page Number Footer (centered at bottom of exact page bounds)
                        if (state.flattenAddPageNumbers) {
                            Text(
                                text = "Page ${pageIdx + 1} of ${state.livePageCount}",
                                style = CleanScanMonoMetricStyle,
                                color = Color.DarkGray,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp),
                            )
                        }

                        // 4. Live Edit PDF Overlays (Images/Signatures, Shapes, Freehand Ink, Text, Crop Frame)
                        val pageOverlay = pageItem?.uid?.let { state.overlaysByPageUid[it] }
                        if ((pageOverlay != null && !pageOverlay.isEmpty) || liveFreehandPoints.size >= 2) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds(),
                            ) {
                                // 4A. Images & Handwritten Signatures
                                pageOverlay?.images.orEmpty().forEach { img ->
                                    val b = if (liveAnnEdit?.first == img.id) liveAnnEdit!!.second else img.bounds
                                    val decoded = decodedOverlayImages[img.imagePath]
                                    if (decoded != null) {
                                        drawImage(
                                            image = decoded,
                                            dstOffset = androidx.compose.ui.unit.IntOffset(
                                                (b.left * size.width).toInt(),
                                                (b.top * size.height).toInt(),
                                            ),
                                            dstSize = IntSize(
                                                ((b.right - b.left) * size.width).toInt().coerceAtLeast(8),
                                                ((b.bottom - b.top) * size.height).toInt().coerceAtLeast(8),
                                            ),
                                        )
                                    }
                                    if (img.id == state.selectedAnnotationId) {
                                        val lx = b.left * size.width
                                        val ty = b.top * size.height
                                        val bw = (b.right - b.left) * size.width
                                        val bh = (b.bottom - b.top) * size.height
                                        drawRect(primaryColor, Offset(lx, ty), Size(bw, bh), style = Stroke(3f))
                                        drawCircle(Color.White, 12f, Offset(lx + bw, ty + bh))
                                        drawCircle(primaryColor, 12f, Offset(lx + bw, ty + bh), style = Stroke(4f))
                                    }
                                }

                                // 4B. Shapes (Rect, Circle, Line, Arrow)
                                pageOverlay?.shapes.orEmpty().forEach { shape ->
                                    val b = if (liveAnnEdit?.first == shape.id) liveAnnEdit!!.second else shape.bounds
                                    val l = b.left * size.width
                                    val t = b.top * size.height
                                    val r = b.right * size.width
                                    val bot = b.bottom * size.height
                                    val col = Color(shape.colorArgb)
                                    val st = Stroke(width = shape.strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    when (shape.kind) {
                                        PdfShapeKind.RECTANGLE -> drawRect(col, Offset(l, t), Size(r - l, bot - t), style = st)
                                        PdfShapeKind.CIRCLE -> drawOval(col, Offset(l, t), Size(r - l, bot - t), style = st)
                                        PdfShapeKind.LINE -> drawLine(col, Offset(l, bot), Offset(r, t), strokeWidth = shape.strokeWidthPx, cap = StrokeCap.Round)
                                        PdfShapeKind.ARROW -> {
                                            drawLine(col, Offset(l, bot), Offset(r, t), strokeWidth = shape.strokeWidthPx, cap = StrokeCap.Round)
                                            val angle = kotlin.math.atan2((t - bot).toDouble(), (r - l).toDouble())
                                            val head = (size.width * 0.03f).coerceAtLeast(14f)
                                            drawLine(
                                                col,
                                                Offset(r, t),
                                                Offset((r - head * kotlin.math.cos(angle - Math.PI / 6)).toFloat(), (t - head * kotlin.math.sin(angle - Math.PI / 6)).toFloat()),
                                                strokeWidth = shape.strokeWidthPx,
                                                cap = StrokeCap.Round,
                                            )
                                            drawLine(
                                                col,
                                                Offset(r, t),
                                                Offset((r - head * kotlin.math.cos(angle + Math.PI / 6)).toFloat(), (t - head * kotlin.math.sin(angle + Math.PI / 6)).toFloat()),
                                                strokeWidth = shape.strokeWidthPx,
                                                cap = StrokeCap.Round,
                                            )
                                        }
                                    }
                                    if (shape.id == state.selectedAnnotationId) {
                                        drawRect(primaryColor, Offset(l, t), Size(r - l, bot - t), style = Stroke(3f))
                                        drawCircle(Color.White, 12f, Offset(r, bot))
                                        drawCircle(primaryColor, 12f, Offset(r, bot), style = Stroke(4f))
                                    }
                                }

                                // 4C. Freehand Ink Strokes (saved + active live stroke)
                                pageOverlay?.strokes.orEmpty().forEach { s ->
                                    if (s.points.size >= 2) {
                                        val p = Path().apply {
                                            moveTo(s.points.first().x * size.width, s.points.first().y * size.height)
                                            for (k in 1 until s.points.size) {
                                                lineTo(s.points[k].x * size.width, s.points[k].y * size.height)
                                            }
                                        }
                                        drawPath(p, Color(s.colorArgb), style = Stroke(s.strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                    }
                                }
                                if (liveFreehandPoints.size >= 2) {
                                    val p = Path().apply {
                                        moveTo(liveFreehandPoints.first().x * size.width, liveFreehandPoints.first().y * size.height)
                                        for (k in 1 until liveFreehandPoints.size) {
                                            lineTo(liveFreehandPoints[k].x * size.width, liveFreehandPoints[k].y * size.height)
                                        }
                                    }
                                    drawPath(p, Color(state.freehandColorArgb), style = Stroke(state.freehandStrokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }

                                // 4D. Text Annotations (font, size & color)
                                pageOverlay?.texts.orEmpty().forEach { txt ->
                                    val b = if (liveAnnEdit?.first == txt.id) liveAnnEdit!!.second else txt.bounds
                                    drawIntoCanvas { c ->
                                        val tf = when (txt.fontFamily) {
                                            PdfFontFamily.SANS -> android.graphics.Typeface.SANS_SERIF
                                            PdfFontFamily.SERIF -> android.graphics.Typeface.SERIF
                                            PdfFontFamily.MONO -> android.graphics.Typeface.MONOSPACE
                                            PdfFontFamily.BOLD -> android.graphics.Typeface.DEFAULT_BOLD
                                        }
                                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                            color = txt.colorArgb.toInt()
                                            textSize = (txt.fontSizeSp * (size.width / 420f)).coerceIn(14f, 120f)
                                            typeface = tf
                                        }
                                        c.nativeCanvas.drawText(txt.text, b.left * size.width, b.top * size.height + paint.textSize, paint)
                                    }
                                    if (txt.id == state.selectedAnnotationId) {
                                        val lx = b.left * size.width
                                        val ty = b.top * size.height
                                        val bw = (b.right - b.left) * size.width
                                        val bh = (b.bottom - b.top) * size.height
                                        drawRect(primaryColor, Offset(lx, ty), Size(bw, bh), style = Stroke(3f))
                                    }
                                }

                                // 4E. Live Crop Preview Veil + Border
                                val crop = pageOverlay?.crop?.takeIf { it.isCropped }
                                if (crop != null) {
                                    val cl = crop.left * size.width
                                    val ct = crop.top * size.height
                                    val cr = crop.right * size.width
                                    val cb = crop.bottom * size.height
                                    val veil = Color.Black.copy(alpha = 0.45f)
                                    drawRect(veil, Offset.Zero, Size(size.width, ct))
                                    drawRect(veil, Offset(0f, cb), Size(size.width, size.height - cb))
                                    drawRect(veil, Offset(0f, ct), Size(cl, cb - ct))
                                    drawRect(veil, Offset(cr, ct), Size(size.width - cr, cb - ct))
                                    drawRect(primaryColor, Offset(cl, ct), Size(cr - cl, cb - ct), style = Stroke(4f))
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = panOffset.x,
                                translationY = panOffset.y,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.livePageCount == 0) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(24.dp),
                            ) {
                                Text("All pages removed", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Tap Undo in the header or open Pages to insert a blank page.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else if (isBlank) {
                            val blankRatio = if (rotation == 90 || rotation == 270) 842f / 595f else 595f / 842f
                            Surface(
                                color = Color.White,
                                shape = MaterialTheme.shapes.extraSmall,
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .aspectRatio(blankRatio)
                                    .clipToBounds(),
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = "Blank Page",
                                        color = Color.LightGray,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                    pageOverlays()
                                }
                            }
                        } else if (bmp != null) {
                            val imgRatio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.3f, 3f)
                            Box(
                                modifier = Modifier
                                    .aspectRatio(imgRatio)
                                    .clipToBounds()
                                    .pointerInput(
                                        pageIdx,
                                        pageWords,
                                        pageRedactionBoxes,
                                        state.currentPageOverlay,
                                        state.redactToolMode,
                                        state.selectedRedactionBoxId,
                                        state.selectedAnnotationId,
                                        selectedWordRange,
                                    ) {
                                        if (isCanvasGestureLocked) {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    if (size.width <= 0 || size.height <= 0) return@detectDragGestures
                                                    val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                                    val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                                    dragOriginNorm = Offset(nx, ny)

                                                    // 1. Check text selection start/end handles
                                                    val curSel = selectedWordRange
                                                    if (curSel != null && pageWords.isNotEmpty()) {
                                                        val fw = pageWords[curSel.first.coerceIn(0, pageWords.lastIndex)]
                                                        val lw = pageWords[curSel.last.coerceIn(0, pageWords.lastIndex)]
                                                        val startPt = Offset(fw.bounds.left * size.width, fw.bounds.bottom * size.height + 10f)
                                                        val endPt = Offset(lw.bounds.right * size.width, lw.bounds.bottom * size.height + 10f)
                                                        val dStart = kotlin.math.hypot((offset.x - startPt.x).toDouble(), (offset.y - startPt.y).toDouble())
                                                        val dEnd = kotlin.math.hypot((offset.x - endPt.x).toDouble(), (offset.y - endPt.y).toDouble())
                                                        if (dStart < 56.0 || dEnd < 56.0) {
                                                            dragOp = if (dStart <= dEnd) CanvasDragOp.SELECT_START_HANDLE else CanvasDragOp.SELECT_END_HANDLE
                                                            return@detectDragGestures
                                                        }
                                                    }

                                                    // 2. Check selected redaction box corners (resize) or interior (move)
                                                    val selBox = pageRedactionBoxes.firstOrNull { it.id == state.selectedRedactionBoxId }
                                                    if (selBox != null) {
                                                        val b = selBox.bounds
                                                        val tl = Offset(b.left * size.width, b.top * size.height)
                                                        val tr = Offset(b.right * size.width, b.top * size.height)
                                                        val bl = Offset(b.left * size.width, b.bottom * size.height)
                                                        val br = Offset(b.right * size.width, b.bottom * size.height)
                                                        val hitCorner = listOf(
                                                            CanvasDragOp.RESIZE_TL to tl,
                                                            CanvasDragOp.RESIZE_TR to tr,
                                                            CanvasDragOp.RESIZE_BL to bl,
                                                            CanvasDragOp.RESIZE_BR to br,
                                                        ).minByOrNull { (_, pt) ->
                                                            kotlin.math.hypot((offset.x - pt.x).toDouble(), (offset.y - pt.y).toDouble())
                                                        }
                                                        if (hitCorner != null) {
                                                            val dist = kotlin.math.hypot(
                                                                (offset.x - hitCorner.second.x).toDouble(),
                                                                (offset.y - hitCorner.second.y).toDouble(),
                                                            )
                                                            if (dist < 52.0) {
                                                                dragOp = hitCorner.first
                                                                initialDragBounds = b
                                                                liveBoxEdit = selBox.id to b
                                                                return@detectDragGestures
                                                            }
                                                        }
                                                        if (hitTestRedactionBox(listOf(selBox), nx, ny) != null) {
                                                            dragOp = CanvasDragOp.MOVE_BOX
                                                            initialDragBounds = b
                                                            liveBoxEdit = selBox.id to b
                                                            return@detectDragGestures
                                                        }
                                                    }

                                                    // 3. Check selected Edit PDF annotation (move or bottom-right resize)
                                                    val selAnnId = state.selectedAnnotationId
                                                    if (selAnnId != null) {
                                                        val curOv = state.currentPageOverlay
                                                        val annBounds = curOv.texts.firstOrNull { it.id == selAnnId }?.bounds
                                                            ?: curOv.images.firstOrNull { it.id == selAnnId }?.bounds
                                                            ?: curOv.shapes.firstOrNull { it.id == selAnnId }?.bounds
                                                        if (annBounds != null) {
                                                            val brPt = Offset(annBounds.right * size.width, annBounds.bottom * size.height)
                                                            val dBr = kotlin.math.hypot((offset.x - brPt.x).toDouble(), (offset.y - brPt.y).toDouble())
                                                            if (dBr < 52.0 && curOv.texts.none { it.id == selAnnId }) {
                                                                dragOp = CanvasDragOp.RESIZE_ANN_BR
                                                                initialDragBounds = annBounds
                                                                liveAnnEdit = selAnnId to annBounds
                                                                return@detectDragGestures
                                                            }
                                                            if (nx in (annBounds.left - 0.03f)..(annBounds.right + 0.03f) &&
                                                                ny in (annBounds.top - 0.03f)..(annBounds.bottom + 0.03f)
                                                            ) {
                                                                dragOp = CanvasDragOp.MOVE_ANNOTATION
                                                                initialDragBounds = annBounds
                                                                liveAnnEdit = selAnnId to annBounds
                                                                return@detectDragGestures
                                                            }
                                                        }
                                                    }

                                                    // 4. Freehand Ink Drawing
                                                    if (state.redactToolMode == PdfRedactToolMode.FREEHAND_DRAW) {
                                                        dragOp = CanvasDragOp.FREEHAND_INK
                                                        liveFreehandPoints = listOf(NormalizedPoint(nx, ny))
                                                        return@detectDragGestures
                                                    }

                                                    // 5. Draw new redaction box when in DRAW_BOX mode
                                                    if (state.redactToolMode == PdfRedactToolMode.DRAW_BOX) {
                                                        dragOp = CanvasDragOp.DRAW_NEW_BOX
                                                        dragStart = offset
                                                        dragEnd = offset
                                                    }
                                                },
                                                onDrag = { change, _ ->
                                                    if (size.width <= 0 || size.height <= 0) return@detectDragGestures
                                                    val pos = change.position
                                                    val nx = (pos.x / size.width).coerceIn(0f, 1f)
                                                    val ny = (pos.y / size.height).coerceIn(0f, 1f)
                                                    when (dragOp) {
                                                        CanvasDragOp.SELECT_START_HANDLE -> {
                                                            val hit = findNearestWordIndex(pageWords, nx, ny, maxDist = 0.2f)
                                                            val cur = selectedWordRange
                                                            if (hit != null && cur != null) {
                                                                selectedWordRange = minOf(hit, cur.last)..maxOf(hit, cur.last)
                                                            }
                                                        }
                                                        CanvasDragOp.SELECT_END_HANDLE -> {
                                                            val hit = findNearestWordIndex(pageWords, nx, ny, maxDist = 0.2f)
                                                            val cur = selectedWordRange
                                                            if (hit != null && cur != null) {
                                                                selectedWordRange = minOf(cur.first, hit)..maxOf(cur.first, hit)
                                                            }
                                                        }
                                                        CanvasDragOp.MOVE_BOX -> {
                                                            val orig = initialDragBounds
                                                            val origin = dragOriginNorm
                                                            val selId = state.selectedRedactionBoxId
                                                            if (orig != null && origin != null && selId != null) {
                                                                val dx = nx - origin.x
                                                                val dy = ny - origin.y
                                                                val w = orig.right - orig.left
                                                                val h = orig.bottom - orig.top
                                                                val newL = (orig.left + dx).coerceIn(0f, 1f - w)
                                                                val newT = (orig.top + dy).coerceIn(0f, 1f - h)
                                                                liveBoxEdit = selId to NormalizedRect.clamped(newL, newT, newL + w, newT + h)
                                                            }
                                                        }
                                                        CanvasDragOp.RESIZE_TL,
                                                        CanvasDragOp.RESIZE_TR,
                                                        CanvasDragOp.RESIZE_BL,
                                                        CanvasDragOp.RESIZE_BR,
                                                        -> {
                                                            val orig = initialDragBounds
                                                            val selId = state.selectedRedactionBoxId
                                                            if (orig != null && selId != null) {
                                                                val minSize = 0.03f
                                                                val next = when (dragOp) {
                                                                    CanvasDragOp.RESIZE_TL -> NormalizedRect.clamped(
                                                                        left = nx.coerceAtMost(orig.right - minSize),
                                                                        top = ny.coerceAtMost(orig.bottom - minSize),
                                                                        right = orig.right,
                                                                        bottom = orig.bottom,
                                                                    )
                                                                    CanvasDragOp.RESIZE_TR -> NormalizedRect.clamped(
                                                                        left = orig.left,
                                                                        top = ny.coerceAtMost(orig.bottom - minSize),
                                                                        right = nx.coerceAtLeast(orig.left + minSize),
                                                                        bottom = orig.bottom,
                                                                    )
                                                                    CanvasDragOp.RESIZE_BL -> NormalizedRect.clamped(
                                                                        left = nx.coerceAtMost(orig.right - minSize),
                                                                        top = orig.top,
                                                                        right = orig.right,
                                                                        bottom = ny.coerceAtLeast(orig.top + minSize),
                                                                    )
                                                                    else -> NormalizedRect.clamped(
                                                                        left = orig.left,
                                                                        top = orig.top,
                                                                        right = nx.coerceAtLeast(orig.left + minSize),
                                                                        bottom = ny.coerceAtLeast(orig.top + minSize),
                                                                    )
                                                                }
                                                                liveBoxEdit = selId to next
                                                            }
                                                        }
                                                        CanvasDragOp.DRAW_NEW_BOX -> {
                                                            dragEnd = pos
                                                        }
                                                        CanvasDragOp.MOVE_ANNOTATION -> {
                                                            val orig = initialDragBounds
                                                            val origin = dragOriginNorm
                                                            val selId = state.selectedAnnotationId
                                                            if (orig != null && origin != null && selId != null) {
                                                                val dx = nx - origin.x
                                                                val dy = ny - origin.y
                                                                val w = orig.right - orig.left
                                                                val h = orig.bottom - orig.top
                                                                val nl = (orig.left + dx).coerceIn(0f, 1f - w)
                                                                val nt = (orig.top + dy).coerceIn(0f, 1f - h)
                                                                liveAnnEdit = selId to NormalizedRect.clamped(nl, nt, nl + w, nt + h)
                                                            }
                                                        }
                                                        CanvasDragOp.RESIZE_ANN_BR -> {
                                                            val orig = initialDragBounds
                                                            val selId = state.selectedAnnotationId
                                                            if (orig != null && selId != null) {
                                                                liveAnnEdit = selId to NormalizedRect.clamped(
                                                                    left = orig.left,
                                                                    top = orig.top,
                                                                    right = nx.coerceAtLeast(orig.left + 0.05f),
                                                                    bottom = ny.coerceAtLeast(orig.top + 0.05f),
                                                                )
                                                            }
                                                        }
                                                        CanvasDragOp.FREEHAND_INK -> {
                                                            liveFreehandPoints = liveFreehandPoints + NormalizedPoint(nx, ny)
                                                        }
                                                        CanvasDragOp.NONE -> Unit
                                                    }
                                                },
                                                onDragEnd = {
                                                    when (dragOp) {
                                                        CanvasDragOp.MOVE_BOX,
                                                        CanvasDragOp.RESIZE_TL,
                                                        CanvasDragOp.RESIZE_TR,
                                                        CanvasDragOp.RESIZE_BL,
                                                        CanvasDragOp.RESIZE_BR,
                                                        -> {
                                                            liveBoxEdit?.let { (id, bounds) ->
                                                                onUpdateRedactionBox(id, bounds, null, null)
                                                            }
                                                        }
                                                        CanvasDragOp.DRAW_NEW_BOX -> {
                                                            val s = dragStart
                                                            val e = dragEnd
                                                            if (s != null && e != null && size.width > 0 && size.height > 0) {
                                                                val rect = NormalizedRect.clamped(
                                                                    left = s.x / size.width,
                                                                    top = s.y / size.height,
                                                                    right = e.x / size.width,
                                                                    bottom = e.y / size.height,
                                                                )
                                                                if ((rect.right - rect.left) > 0.02f && (rect.bottom - rect.top) > 0.02f) {
                                                                    onAddRedactionBox(rect)
                                                                }
                                                            }
                                                        }
                                                        CanvasDragOp.MOVE_ANNOTATION,
                                                        CanvasDragOp.RESIZE_ANN_BR,
                                                        -> {
                                                            liveAnnEdit?.let { (id, b) ->
                                                                onMoveAnnotationBounds(id, b)
                                                            }
                                                        }
                                                        CanvasDragOp.FREEHAND_INK -> {
                                                            if (liveFreehandPoints.size >= 2) {
                                                                onAddFreehandStroke(liveFreehandPoints)
                                                            }
                                                        }
                                                        else -> Unit
                                                    }
                                                    dragOp = CanvasDragOp.NONE
                                                    dragStart = null
                                                    dragEnd = null
                                                    liveBoxEdit = null
                                                    liveAnnEdit = null
                                                    liveFreehandPoints = emptyList()
                                                    initialDragBounds = null
                                                    dragOriginNorm = null
                                                },
                                                onDragCancel = {
                                                    dragOp = CanvasDragOp.NONE
                                                    dragStart = null
                                                    dragEnd = null
                                                    liveBoxEdit = null
                                                    liveAnnEdit = null
                                                    liveFreehandPoints = emptyList()
                                                    initialDragBounds = null
                                                    dragOriginNorm = null
                                                },
                                            )
                                        }
                                    }
                                    .pointerInput(
                                        pageIdx,
                                        links,
                                        pageWords,
                                        pageRedactionBoxes,
                                        state.currentPageOverlay,
                                        state.selectedAnnotationId,
                                        state.redactToolMode,
                                    ) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                if (!isCanvasGestureLocked) {
                                                    if (scale > 1.15f) {
                                                        scale = 1f
                                                        panOffset = Offset.Zero
                                                    } else {
                                                        scale = 2.4f
                                                    }
                                                }
                                            },
                                            onLongPress = { pressPos ->
                                                if (size.width > 0 && size.height > 0 && state.redactToolMode != PdfRedactToolMode.DRAW_BOX) {
                                                    val nx = pressPos.x / size.width
                                                    val ny = pressPos.y / size.height
                                                    val hitWord = findNearestWordIndex(pageWords, nx, ny)
                                                    if (hitWord != null) {
                                                        onSelectRedactionBox(null)
                                                        selectedWordRange = hitWord..hitWord
                                                    } else {
                                                        Toast.makeText(context, "No selectable text here", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            onTap = { tapPos ->
                                                if (size.width <= 0 || size.height <= 0) return@detectTapGestures
                                                val nx = tapPos.x / size.width
                                                val ny = tapPos.y / size.height

                                                // 1A. Tap on any Edit PDF annotation (Text, Image/Signature, Shape) selects it
                                                val curOv = state.currentPageOverlay
                                                val hitAnnId = curOv.texts.lastOrNull { nx in it.bounds.left..it.bounds.right && ny in it.bounds.top..it.bounds.bottom }?.id
                                                    ?: curOv.images.lastOrNull { nx in it.bounds.left..it.bounds.right && ny in it.bounds.top..it.bounds.bottom }?.id
                                                    ?: curOv.shapes.lastOrNull { nx in it.bounds.left..it.bounds.right && ny in it.bounds.top..it.bounds.bottom }?.id
                                                if (hitAnnId != null) {
                                                    selectedWordRange = null
                                                    onSelectRedactionBox(null)
                                                    onSelectAnnotation(hitAnnId)
                                                    return@detectTapGestures
                                                }

                                                // 1B. Tap on any existing redaction box selects it for drag/resize/rotate/delete
                                                val hitBox = hitTestRedactionBox(pageRedactionBoxes, nx, ny)
                                                if (hitBox != null) {
                                                    selectedWordRange = null
                                                    onSelectAnnotation(null)
                                                    onSelectRedactionBox(hitBox.id)
                                                    return@detectTapGestures
                                                }

                                                // 2. In SELECT_TEXT redact mode, single-tap selects a word directly on canvas
                                                if (state.redactToolMode == PdfRedactToolMode.SELECT_TEXT) {
                                                    val hitWord = findNearestWordIndex(pageWords, nx, ny)
                                                    if (hitWord != null) {
                                                        onSelectRedactionBox(null)
                                                        onSelectAnnotation(null)
                                                        selectedWordRange = hitWord..hitWord
                                                        return@detectTapGestures
                                                    }
                                                }

                                                // 3. Clear active selection/box if tapping elsewhere
                                                if (selectedWordRange != null || state.selectedRedactionBoxId != null || state.selectedAnnotationId != null) {
                                                    selectedWordRange = null
                                                    onSelectRedactionBox(null)
                                                    onSelectAnnotation(null)
                                                    return@detectTapGestures
                                                }

                                                // 4. Tap detected link/email/phone directly on canvas
                                                if (links.isNotEmpty()) {
                                                    val hit = links.firstOrNull { link ->
                                                        nx in (link.bounds.left - 0.03f)..(link.bounds.right + 0.03f) &&
                                                            ny in (link.bounds.top - 0.025f)..(link.bounds.bottom + 0.025f)
                                                    }
                                                    if (hit != null) {
                                                        onOpenLinkUri(hit.uriString)
                                                    }
                                                }
                                            },
                                        )
                                    },
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "PDF Page ${pageIdx + 1}",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = grayFilter,
                                    modifier = Modifier.fillMaxSize(),
                                )

                                // Interactive link / email / phone underlines directly on page
                                if (links.isNotEmpty()) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        links.forEach { link ->
                                            val lx = link.bounds.left * size.width
                                            val rx = link.bounds.right * size.width
                                            val by = link.bounds.bottom * size.height
                                            val ty = link.bounds.top * size.height
                                            drawRect(
                                                color = primaryColor.copy(alpha = 0.16f),
                                                topLeft = Offset(lx, ty),
                                                size = Size(rx - lx, by - ty),
                                            )
                                            drawLine(
                                                color = primaryColor.copy(alpha = 0.85f),
                                                start = Offset(lx, by),
                                                end = Offset(rx, by),
                                                strokeWidth = 3f,
                                            )
                                        }
                                    }
                                }

                                // Exact WYSIWYG Watermark, Stamp & Page Number overlays clipped to page!
                                pageOverlays()
                            }
                        } else {
                            CircularProgressIndicator()
                        }
                    }
                }

                // Floating On-Canvas Text Selection Action Bar (Copy / Select All / Redact / Share)
                val activeSelRange = selectedWordRange
                val curWords = state.currentPageWords
                if (activeSelRange != null && curWords.isNotEmpty()) {
                    val sIdx = activeSelRange.first.coerceIn(0, curWords.lastIndex)
                    val eIdx = activeSelRange.last.coerceIn(sIdx, curWords.lastIndex)
                    val selectedWordsList = curWords.subList(sIdx, eIdx + 1)
                    val selectedTextStr = selectedWordsList.joinToString(" ") { it.text }
                    Surface(
                        shape = CircleShape,
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            TextButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("PDF Text", selectedTextStr))
                                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                    selectedWordRange = null
                                },
                            ) { Text("Copy") }
                            TextButton(
                                onClick = { selectedWordRange = 0..curWords.lastIndex },
                            ) { Text("Select All") }
                            TextButton(
                                onClick = {
                                    onRedactWords(selectedWordsList)
                                    selectedWordRange = null
                                },
                            ) { Text("Redact") }
                            TextButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, selectedTextStr)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share text"))
                                    selectedWordRange = null
                                },
                            ) { Text("Share") }
                        }
                    }
                }

                // Floating On-Canvas Redaction Shape Editor Bar (Rotate -15/+15, Solid/Mosaic, Delete)
                val selectedBox = state.currentPageRedactionBoxes.firstOrNull { it.id == state.selectedRedactionBoxId }
                if (selectedBox != null) {
                    Surface(
                        shape = CircleShape,
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            TextButton(
                                onClick = {
                                    onUpdateRedactionBox(selectedBox.id, null, (selectedBox.rotationDegrees - 15f) % 360f, null)
                                },
                            ) { Text("-15°") }
                            TextButton(
                                onClick = {
                                    onUpdateRedactionBox(selectedBox.id, null, (selectedBox.rotationDegrees + 15f) % 360f, null)
                                },
                            ) { Text("+15°") }
                            TextButton(
                                onClick = {
                                    val nextMode = if (selectedBox.mode == RedactionMode.SOLID_MASK) {
                                        RedactionMode.MOSAIC
                                    } else {
                                        RedactionMode.SOLID_MASK
                                    }
                                    onUpdateRedactionBox(selectedBox.id, null, null, nextMode)
                                },
                            ) {
                                Text(if (selectedBox.mode == RedactionMode.SOLID_MASK) "Mosaic" else "Solid")
                            }
                            IconButton(
                                onClick = { onDeleteRedactionBox(selectedBox.id) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete redact shape",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Floating On-Canvas Selected Annotation Bar (Edit Text/Style + Delete + Done)
                val selAnnId = state.selectedAnnotationId
                if (selAnnId != null) {
                    val isSelectedText = state.currentPageOverlay.texts.any { it.id == selAnnId }
                    Surface(
                        shape = CircleShape,
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            if (isSelectedText) {
                                TextButton(onClick = { onEditTextAnnotation(selAnnId) }) { Text("Edit Style") }
                            } else {
                                Text(
                                    text = "Drag to move · Corner to resize",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDeleteAnnotation(selAnnId) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete annotation",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            TextButton(onClick = { onSelectAnnotation(null) }) { Text("Done") }
                        }
                    }
                }

                // Floating Page + Smooth Manual Zoom HUD
                Surface(
                    shape = CircleShape,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        IconButton(onClick = onPrevPage, enabled = state.currentPageIndex > 0) {
                            Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = "Previous Page")
                        }
                        Text(
                            text = "${state.currentPageIndex + 1}/${state.livePageCount}",
                            style = CleanScanMonoMetricStyle,
                        )
                        IconButton(onClick = onNextPage, enabled = state.currentPageIndex < state.livePageCount - 1) {
                            Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = "Next Page")
                        }
                        IconButton(
                            onClick = {
                                val next = (scale - 0.4f).coerceAtLeast(1f)
                                scale = next
                                panOffset = clampOffset(panOffset, next)
                            },
                            enabled = scale > 1.05f,
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Zoom Out")
                        }
                        Text(
                            text = "${(scale * 100).toInt()}%",
                            style = CleanScanMonoMetricStyle,
                        )
                        IconButton(
                            onClick = {
                                val next = (scale + 0.4f).coerceAtMost(4f)
                                scale = next
                                panOffset = clampOffset(panOffset, next)
                            },
                            enabled = scale < 3.95f,
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Zoom In")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizePagesSheetContent(
    state: PdfStudioUiState,
    onGoToPage: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRotate: (Int) -> Unit,
    onDuplicate: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onInsertBlank: () -> Unit,
    onReset: () -> Unit,
    onApplySave: () -> Unit,
    onSplitRange: (String) -> Unit,
) {
    var splitRangeInput by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Organize & Split Pages (${state.organizerPages.size})", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onReset) { Text("Reset") }
        }

        OrganizerListContent(
            pages = state.organizerPages,
            deletingPageUids = state.deletingPageUids,
            collapsingPageUids = state.collapsingPageUids,
            currentPageIndex = state.currentPageIndex,
            onSelectPage = onGoToPage,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onRotate = onRotate,
            onDuplicate = onDuplicate,
            onRemoveByUid = { uid ->
                val idx = state.organizerPages.indexOfFirst { it.uid == uid }
                if (idx >= 0) onRemove(idx)
            },
            modifier = Modifier.fillMaxWidth().height(260.dp),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
                onClick = onInsertBlank,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Blank Page")
            }
            ExpressivePrimaryButton(
                text = "Save Organized PDF",
                onClick = onApplySave,
                modifier = Modifier.weight(1f),
            )
        }

        Text("Quick Split by Page Range", style = MaterialTheme.typography.titleMedium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = splitRangeInput,
                onValueChange = { splitRangeInput = it },
                placeholder = { Text("e.g. 1-3, 5") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                onClick = { onSplitRange(splitRangeInput) },
                enabled = splitRangeInput.isNotBlank(),
                modifier = Modifier.defaultMinSize(minHeight = 52.dp),
            ) {
                Text("Split")
            }
        }
    }
}

@Composable
private fun OrganizerListContent(
    pages: List<OrganizerPageItem>,
    deletingPageUids: Set<String> = emptySet(),
    collapsingPageUids: Set<String> = emptySet(),
    currentPageIndex: Int,
    onSelectPage: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRotate: (Int) -> Unit,
    onDuplicate: (Int) -> Unit,
    onRemoveByUid: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeNonDeletingCount = pages.count { it.uid !in deletingPageUids && it.uid !in collapsingPageUids }
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(pages, key = { _, item -> item.uid }) { idx, item ->
            val isDeleting = item.uid in deletingPageUids
            val isCollapsing = item.uid in collapsingPageUids
            val label = if (item.sourcePageIndex < 0) {
                "Blank Page"
            } else {
                "Page ${item.sourcePageIndex + 1}" + if (item.rotationDegrees != 0) " · ${item.rotationDegrees}°" else ""
            }
            AnimatedVisibility(
                visible = !isCollapsing,
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(animationSpec = tween(240)),
                modifier = Modifier.animateItem(),
            ) {
                Card(
                    onClick = { if (!isDeleting && item.sourcePageIndex >= 0) onSelectPage(item.sourcePageIndex) },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isDeleting -> MaterialTheme.colorScheme.error
                            item.sourcePageIndex == currentPageIndex ->
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ),
                ) {
                    if (isDeleting) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Deleted",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onError,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${idx + 1}. $label",
                                style = MaterialTheme.typography.titleSmall.withTabularNumerals(),
                                modifier = Modifier.weight(1f),
                            )
                            Row {
                                IconButton(onClick = { onMoveUp(idx) }, enabled = idx > 0, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveDown(idx) }, enabled = idx < pages.lastIndex, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onRotate(idx) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = "Rotate 90°", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDuplicate(idx) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveByUid(item.uid) },
                                    enabled = activeNonDeletingCount > 1,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompressSheetContent(
    state: PdfStudioUiState,
    onTargetKbChange: (Int) -> Unit,
    onGrayscaleChange: (Boolean) -> Unit,
    onCompress: () -> Unit,
) {
    val currentKb = ((state.metadata?.sizeBytes ?: 0L) / 1024L).coerceAtLeast(1)
    val presets = listOf(100, 200, 500, 1024)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Target-Size PDF Compressor", style = MaterialTheme.typography.headlineSmall)

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Current Size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(FileSizeFormatter.formatBytes(state.metadata?.sizeBytes ?: 0L), style = MaterialTheme.typography.titleLarge.withTabularNumerals())
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Target Limit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "<= ${FileSizeFormatter.formatKb(state.targetCompressKb)}",
                        style = MaterialTheme.typography.titleLarge.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { kb ->
                FilterChip(
                    selected = state.targetCompressKb == kb,
                    onClick = { onTargetKbChange(kb) },
                    label = { Text(if (kb >= 1024) "1 MB" else "$kb KB") },
                )
            }
        }

        Slider(
            value = state.targetCompressKb.toFloat(),
            onValueChange = { onTargetKbChange(it.toInt()) },
            valueRange = 50f..2000f,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Grayscale Print-Ink Saver", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Converts pages to crisp grayscale for smaller KYC/exam uploads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ExpressiveSwitch(checked = state.compressGrayscale, onCheckedChange = onGrayscaleChange)
        }

        ExpressivePrimaryButton(
            text = "Compress to Copy",
            onClick = onCompress,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MergeSheetContent(
    queue: List<String>,
    onAddMore: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMerge: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Merge PDFs (${queue.size})", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Add PDFs in the order you want them combined into one offline file.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        queue.forEachIndexed { idx, path ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${idx + 1}. ${File(path).name}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Row {
                        IconButton(onClick = { onMoveUp(idx) }, enabled = idx > 0, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRemove(idx) }, enabled = queue.size > 1, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = onAddMore,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add PDFs to Merge")
        }

        ExpressivePrimaryButton(
            text = "Merge ${queue.size} PDFs",
            onClick = onMerge,
            enabled = queue.size >= 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FlattenSheetContent(
    state: PdfStudioUiState,
    onRedactionModeChange: (RedactionMode) -> Unit,
    onStartSelectTextRedact: () -> Unit,
    onStartDrawRedact: () -> Unit,
    onClearPageRedactions: () -> Unit,
    onWatermarkEnabled: (Boolean) -> Unit,
    onWatermarkText: (String) -> Unit,
    onStampChange: (String) -> Unit,
    onPageNumbersChange: (Boolean) -> Unit,
    onApplyFlatten: () -> Unit,
) {
    val stamps = listOf("", "APPROVED", "CONFIDENTIAL", "DRAFT", "VERIFIED")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PrivacyTrustBadge(text = "Irreversible Redact & Flatten · 0 Hidden Chars")
        Text("Redact, Flatten & Watermark", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Mask sensitive areas irreversibly and rasterize pages in live preview. Changes are saved only when you tap Save in the header.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Irreversible Redact Style (No Blur)", style = MaterialTheme.typography.titleMedium)
        ExpressiveConnectedButtonGroup(
            options = listOf("Solid Mask", "Mosaic"),
            selectedIndex = if (state.selectedRedactionMode == RedactionMode.SOLID_MASK) 0 else 1,
            onSelect = { idx ->
                onRedactionModeChange(if (idx == 0) RedactionMode.SOLID_MASK else RedactionMode.MOSAIC)
            },
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilledTonalButton(
                onClick = onStartSelectTextRedact,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Select Text")
            }
            FilledTonalButton(
                onClick = onStartDrawRedact,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Draw Shape")
            }
        }

        if (state.currentPageRedactionBoxes.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${state.currentPageRedactionBoxes.size} redact shape(s) on this page (tap any shape on canvas to drag, resize, rotate or delete)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearPageRedactions) {
                    Text("Clear")
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Diagonal Watermark", style = MaterialTheme.typography.titleMedium)
            ExpressiveSwitch(checked = state.flattenWatermarkEnabled, onCheckedChange = onWatermarkEnabled)
        }

        if (state.flattenWatermarkEnabled) {
            OutlinedTextField(
                value = state.flattenWatermarkText,
                onValueChange = onWatermarkText,
                label = { Text("Watermark text") },
                placeholder = { Text("e.g. For Verification Only · Dec 2026") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Text("Corner Stamp", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stamps) { stamp ->
                FilterChip(
                    selected = state.flattenStamp == stamp,
                    onClick = { onStampChange(stamp) },
                    label = { Text(if (stamp.isEmpty()) "None" else stamp) },
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Add Page Numbers (Page 1 of N)", style = MaterialTheme.typography.titleMedium)
            ExpressiveSwitch(checked = state.flattenAddPageNumbers, onCheckedChange = onPageNumbersChange)
        }

        ExpressivePrimaryButton(
            text = if (state.isFlattened) "Flatten Active (Tap Save to Export)" else "Flatten",
            onClick = onApplyFlatten,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MoreToolsSheetContent(
    readingMode: ReadingMode,
    makeOcrReadable: Boolean,
    isAlreadyOcrReadable: Boolean,
    vaultEnabled: Boolean,
    onMakeOcrReadableChange: (Boolean) -> Unit,
    onReadingModeChange: (ReadingMode) -> Unit,
    onOpenAnotherPdf: () -> Unit,
    onExportToImages: () -> Unit,
    onAddToVault: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("PDF Tools & Reading Mode", style = MaterialTheme.typography.headlineSmall)

        Text("Reading Mode", style = MaterialTheme.typography.titleMedium)
        ExpressiveConnectedButtonGroup(
            options = listOf("Light", "Sepia", "Night"),
            selectedIndex = ReadingMode.entries.indexOf(readingMode),
            onSelect = { idx -> onReadingModeChange(ReadingMode.entries[idx]) },
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Make PDF OCR-Readable", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (isAlreadyOcrReadable) {
                        "Already has embedded text · Toggle on to refresh via offline OCR on Save"
                    } else {
                        "Embeds an invisible searchable OCR text layer on Save (100% offline)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ExpressiveSwitch(checked = makeOcrReadable, onCheckedChange = onMakeOcrReadableChange)
        }

        FilledTonalButton(
            onClick = onOpenAnotherPdf,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Another PDF")
        }

        FilledTonalButton(
            onClick = onExportToImages,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export All Pages as JPEG Images")
        }

        Button(
            onClick = onAddToVault,
            enabled = vaultEnabled,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add to Vault")
        }
        if (!vaultEnabled) {
            Text(
                text = "Enable Secure Vault Lock in Settings to add PDFs to Vault.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Reusable KYC Irreversible PDF Redactor embedded directly inside CleanScan's KYC Redact tab.
 * Reuses PdfStudioViewModel, PdfCanvasPane, and FlattenSheetContent (ONLY Redact, Watermark, Stamp, Save & Add to Vault).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycPdfRedactorRoute(
    viewModel: PdfStudioViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val vaultEnabled by viewModel.vaultEnabled.collectAsStateWithLifecycle()
    val libraryPdfs by viewModel.libraryPdfDocuments.collectAsStateWithLifecycle()

    var showLibraryPicker by rememberSaveable { mutableStateOf(false) }
    var showRedactOptionsSheet by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var pendingSaveToVault by rememberSaveable { mutableStateOf(false) }
    var saveFileNameInput by rememberSaveable { mutableStateOf("") }

    val cacheDir = remember { File(context.cacheDir, "kyc_redact_pdf").apply { mkdirs() } }
    val vaultDir = remember { File(context.noBackupFilesDir, "vault").apply { mkdirs() } }
    val exportDir = remember { File(context.filesDir, "documents").apply { mkdirs() } }

    LaunchedEffect(state.lastMessage) {
        if (state.lastMessage != null) {
            delay(5_000L)
            viewModel.clearLastMessage()
        }
    }

    val importPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            copyPdfUriToDir(context, uri, cacheDir)?.let { localCopy ->
                viewModel.openPdf(localCopy, libraryDocId = null)
            }
        }
    }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri ->
        val vaultAfterSave = pendingSaveToVault
        pendingSaveToVault = false
        if (targetUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    targetUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            val savedStem = resolvePdfDisplayStem(context, targetUri) ?: saveFileNameInput.trim()
            viewModel.saveAllLiveChangesToStream(
                tempDir = context.cacheDir,
                writeToTarget = { tempPdf ->
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        tempPdf.inputStream().use { input -> input.copyTo(out) }
                        out.flush()
                        true
                    } ?: false
                },
                savedStorageUri = targetUri.toString(),
                savedTitle = savedStem,
                addToLibrary = !vaultAfterSave,
                alsoVaultDir = if (vaultAfterSave) vaultDir else null,
                allowSaveWithoutChanges = vaultAfterSave,
                onSavedSuccess = {
                    val msg = if (vaultAfterSave) "Added to Vault" else "Saved"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

    fun openSaveFlow(addToVaultAfter: Boolean) {
        val defaultStem = state.activePdfPath
            ?.let { File(it).nameWithoutExtension }
            ?.replace(Regex("""[^\w\- ]"""), "_")
            ?.trim()
            ?.take(36)
            ?.ifBlank { null }
            ?: "CleanScan_Redacted"
        saveFileNameInput = "${defaultStem}_Redacted"
        pendingSaveToVault = addToVaultAfter
        showSaveDialog = true
    }

    if (state.activePdfPath == null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    )
                    Text("KYC Irreversible Redactor", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Choose a PDF from your Library or import a PDF to redact text or shapes irreversibly, add watermarks & stamps, and save or lock into Vault.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ExpressivePrimaryButton(
                        text = "Choose from Library",
                        onClick = { showLibraryPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ExpressiveMorphingTonalButton(
                        onClick = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import PDF")
                    }
                }
            }
        }
    } else {
        val widthClass = rememberCleanScanWidthClass()
        val totalMaskCount = remember(state.redactionBoxesByPageUid) {
            state.redactionBoxesByPageUid.values.sumOf { it.size }
        }
        val docName = state.metadata?.title
            ?.takeIf { it.isNotBlank() }
            ?: state.activePdfPath?.let { File(it).nameWithoutExtension }
            ?: "Document"
        val isSolid = state.selectedRedactionMode == RedactionMode.SOLID_MASK
        val hasOverlays = (state.flattenWatermarkEnabled && state.flattenWatermarkText.isNotBlank()) ||
            state.flattenStamp.isNotBlank() ||
            state.flattenAddPageNumbers

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = if (widthClass == CleanScanWidthClass.COMPACT) 82.dp else 10.dp),
        ) {
            // 1. Expressive Top Command Strip: Close + Document Context & Live Mask Count + Undo/Redo/Reset + Save & Vault
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Row A: Close + Document Title + Live Telemetry Pill + Save & Vault
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveMorphingTonalIconButton(
                            onClick = viewModel::closePdf,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Clear PDF",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = docName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$totalMaskCount mask${if (totalMaskCount == 1) "" else "s"} · ${if (isSolid) "Solid Mask" else "Mosaic"}",
                                style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                        ExpressiveMorphingIconButton(
                            onClick = { openSaveFlow(addToVaultAfter = false) },
                            enabled = state.canSave,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = "Save Redacted PDF", modifier = Modifier.size(18.dp))
                        }
                        ExpressiveMorphingTonalButton(
                            onClick = { openSaveFlow(addToVaultAfter = true) },
                            enabled = vaultEnabled && !state.isBusy && state.organizerPages.isNotEmpty() && !state.isSignedReadOnlyLock,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Vault", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Row B: Subtle History & Mode Bar (Undo | Redo | Reset  ·  Active Tool Hint)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExpressiveMorphingTonalIconButton(
                                onClick = viewModel::undo,
                                enabled = state.canUndo,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                            }
                            ExpressiveMorphingTonalIconButton(
                                onClick = viewModel::redo,
                                enabled = state.canRedo,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                            }
                            ExpressiveMorphingTonalIconButton(
                                onClick = viewModel::resetAllEdits,
                                enabled = state.canSave,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset all edits", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Contextual live mode chip
                        val modeLabel = when (state.redactToolMode) {
                            PdfRedactToolMode.SELECT_TEXT -> "Tap / drag text to redact"
                            PdfRedactToolMode.DRAW_BOX -> "Drag on page to draw mask"
                            else -> "Zero Gaussian Blur · Offline"
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (state.redactToolMode != PdfRedactToolMode.NONE) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (state.redactToolMode != PdfRedactToolMode.NONE) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (state.isBusy) {
                ExpressiveWavyLinearIndicator(modifier = Modifier.fillMaxWidth())
            }

            // 2. Expansive Live PDF Canvas (or clean encrypted/error notice if user picked a locked PDF)
            if (state.isEncryptedLocked || state.loadError != null) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = if (state.isEncryptedLocked) "Password-Protected PDF" else "Unable to Open PDF",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = if (state.isEncryptedLocked) {
                                    "Unlock this PDF in CleanScan PDF Studio first, then import the unlocked copy here to redact."
                                } else {
                                    state.loadError ?: "This file could not be read."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ExpressivePrimaryButton(
                                text = "Choose Another PDF",
                                onClick = viewModel::closePdf,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                PdfCanvasPane(
                    state = state,
                    onPrevPage = viewModel::previousPage,
                    onNextPage = viewModel::nextPage,
                    onEditSignedCopy = { viewModel.editCopyOfSignedPdf(exportDir) },
                    onOpenLinkUri = { uriStr -> openExternalLink(context, uriStr) },
                    onOpenPicker = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                    onImagesToPdf = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                    onOpenOutput = { outPath -> viewModel.openPdf(outPath) },
                    onShareOutput = { outPath -> sharePdfFile(context, outPath) },
                    onAddRedactionBox = viewModel::addRedactionBoxToCurrentPage,
                    onSelectRedactionBox = viewModel::selectRedactionBox,
                    onUpdateRedactionBox = { id, bounds, rot, mode ->
                        viewModel.updateRedactionBox(id, bounds, rot, mode, recordUndo = true)
                    },
                    onDeleteRedactionBox = viewModel::deleteRedactionBox,
                    onRedactWords = viewModel::redactSelectedWords,
                    onClearPageRedactions = viewModel::clearCurrentPageRedactions,
                    onExitRedactMode = { viewModel.setRedactToolMode(PdfRedactToolMode.NONE) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }

            // 3. Zero-Overlap Elevated Material 3 Expressive KYC Tool Capsule (sits cleanly ABOVE the floating NavBar)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KycDockToolItem(
                        icon = Icons.Outlined.Title,
                        label = "Text",
                        selected = state.redactToolMode == PdfRedactToolMode.SELECT_TEXT,
                        onClick = {
                            val next = if (state.redactToolMode == PdfRedactToolMode.SELECT_TEXT) {
                                PdfRedactToolMode.NONE
                            } else {
                                PdfRedactToolMode.SELECT_TEXT
                            }
                            viewModel.setRedactToolMode(next)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    KycDockToolItem(
                        icon = Icons.Outlined.CropFree,
                        label = "Draw",
                        selected = state.redactToolMode == PdfRedactToolMode.DRAW_BOX,
                        onClick = {
                            val next = if (state.redactToolMode == PdfRedactToolMode.DRAW_BOX) {
                                PdfRedactToolMode.NONE
                            } else {
                                PdfRedactToolMode.DRAW_BOX
                            }
                            viewModel.setRedactToolMode(next)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    KycDockToolItem(
                        icon = if (isSolid) Icons.Outlined.Square else Icons.Outlined.GridOn,
                        label = if (isSolid) "Solid" else "Mosaic",
                        selected = false,
                        accentTint = true,
                        onClick = {
                            val nextStyle = if (isSolid) RedactionMode.MOSAIC else RedactionMode.SOLID_MASK
                            viewModel.setRedactionMode(nextStyle)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    KycDockToolItem(
                        icon = Icons.Outlined.Tune,
                        label = "Stamp",
                        selected = hasOverlays,
                        onClick = { showRedactOptionsSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    // Choose PDF from Library Sheet (PDF-only)
    if (showLibraryPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLibraryPicker = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Choose PDF from Library", style = MaterialTheme.typography.headlineSmall)
                if (libraryPdfs.isEmpty()) {
                    Text(
                        text = "No PDFs in Library yet. Tap Import PDF below to pick one from storage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().height(320.dp),
                    ) {
                        items(libraryPdfs, key = { it.id }) { doc ->
                            Card(
                                onClick = {
                                    showLibraryPicker = false
                                    if (doc.filePath.startsWith("content://")) {
                                        val copied = copyPdfUriToDir(context, Uri.parse(doc.filePath), cacheDir)
                                        if (copied != null) {
                                            viewModel.openPdf(copied, libraryDocId = doc.id)
                                        } else {
                                            Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                                        }
                                    } else if (File(doc.filePath).exists()) {
                                        viewModel.openPdf(doc.filePath, libraryDocId = doc.id)
                                    } else {
                                        Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CleanScanPdfAppIcon(size = 34.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text(
                                            text = "${doc.pageCount} page${if (doc.pageCount == 1) "" else "s"} · ${FileSizeFormatter.formatBytes(doc.sizeBytes)}",
                                            style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                FilledTonalButton(
                    onClick = {
                        showLibraryPicker = false
                        importPdfLauncher.launch(arrayOf("application/pdf"))
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import PDF from Storage")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Zero-Redundancy Watermark, Stamp & Page Numbers Sheet (all Redact & Style controls live on the dock)
    if (showRedactOptionsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRedactOptionsSheet = false },
            sheetState = sheetState,
        ) {
            KycOverlaysSheetContent(
                state = state,
                onWatermarkEnabled = viewModel::setFlattenWatermarkEnabled,
                onWatermarkText = viewModel::setFlattenWatermarkText,
                onStampChange = viewModel::setFlattenStamp,
                onPageNumbersChange = viewModel::setFlattenAddPageNumbers,
                onDone = { showRedactOptionsSheet = false },
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Save / Save & Add to Vault Confirmation Dialog
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = {
                showSaveDialog = false
                pendingSaveToVault = false
            },
            title = { Text(if (pendingSaveToVault) "Save & Add to Vault" else "Save Redacted PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (pendingSaveToVault) {
                            "Confirm the file name and save location first — it will then be encrypted into your Biometric Vault."
                        } else {
                            "Confirm or edit the file name, then pick a destination folder. Saved PDFs appear in Library."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = saveFileNameInput,
                        onValueChange = { saveFileNameInput = it },
                        label = { Text("File name") },
                        suffix = { Text(".pdf") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = null,
            confirmButton = {
                ExpressiveDialogActionRow(
                    dismissText = "Cancel",
                    onDismiss = {
                        showSaveDialog = false
                        pendingSaveToVault = false
                    },
                    confirmText = if (pendingSaveToVault) "Save & Vault" else "Save",
                    onConfirm = {
                        val stem = saveFileNameInput
                            .replace(Regex("""[^\w\- ]"""), "_")
                            .trim()
                            .ifBlank { "CleanScan_Redacted" }
                        showSaveDialog = false
                        saveDocumentLauncher.launch("$stem.pdf")
                    },
                    confirmEnabled = saveFileNameInput.isNotBlank(),
                )
            },
        )
    }
}

@Composable
private fun KycDockToolItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentTint: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = when {
            selected -> MaterialTheme.colorScheme.onPrimaryContainer
            accentTint -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun KycOverlaysSheetContent(
    state: PdfStudioUiState,
    onWatermarkEnabled: (Boolean) -> Unit,
    onWatermarkText: (String) -> Unit,
    onStampChange: (String) -> Unit,
    onPageNumbersChange: (Boolean) -> Unit,
    onDone: () -> Unit,
) {
    val stamps = listOf("", "APPROVED", "CONFIDENTIAL", "DRAFT", "VERIFIED")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PrivacyTrustBadge(text = "Irreversible Bake on Save · 0 Hidden Chars")
        Text("Watermark & Stamp", style = MaterialTheme.typography.headlineSmall)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Diagonal Watermark", style = MaterialTheme.typography.titleMedium)
            ExpressiveSwitch(checked = state.flattenWatermarkEnabled, onCheckedChange = onWatermarkEnabled)
        }

        if (state.flattenWatermarkEnabled) {
            OutlinedTextField(
                value = state.flattenWatermarkText,
                onValueChange = onWatermarkText,
                label = { Text("Watermark text") },
                placeholder = { Text("e.g. For Verification Only · Dec 2026") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Text("Corner Stamp", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stamps) { stamp ->
                FilterChip(
                    selected = state.flattenStamp == stamp,
                    onClick = { onStampChange(stamp) },
                    label = { Text(if (stamp.isEmpty()) "None" else stamp) },
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Add Page Numbers (Page 1 of N)", style = MaterialTheme.typography.titleMedium)
            ExpressiveSwitch(checked = state.flattenAddPageNumbers, onCheckedChange = onPageNumbersChange)
        }

        ExpressivePrimaryButton(
            text = "Done",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun resolvePdfDisplayStem(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val raw = cursor.getString(0) ?: return@use null
            raw.substringBeforeLast('.').replace(Regex("""[^\w\- ]"""), "_").trim().take(48).ifBlank { null }
        } else {
            null
        }
    }
}.getOrNull()

private fun openExternalLink(context: Context, uriString: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun copyPdfUriToDir(context: Context, uri: Uri, dir: File): String? {
    val stem = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val raw = cursor.getString(0) ?: return@use null
                raw.substringBeforeLast('.').replace(Regex("""[^\w\- ]"""), "_").trim().take(40).ifBlank { null }
            } else {
                null
            }
        }
    }.getOrNull() ?: "Document_${SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())}"

    var candidate = File(dir, "$stem.pdf")
    var idx = 2
    while (candidate.exists()) {
        candidate = File(dir, "${stem}_$idx.pdf")
        idx++
    }
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            candidate.outputStream().use { output -> input.copyTo(output) }
        }
        candidate.absolutePath.takeIf { candidate.exists() && candidate.length() > 0L }
    }.getOrNull()
}

private fun sharePdfFile(context: Context, path: String) {
    val file = File(path)
    if (!file.exists()) return
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share PDF"))
}

private fun saveImagesToMediaStoreGallery(
    context: Context,
    filePaths: List<String>,
    mimeType: String,
): Int {
    var savedCount = 0
    val resolver = context.contentResolver
    filePaths.forEach { path ->
        val src = File(path)
        if (!src.exists()) return@forEach
        val ok = runCatching {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, src.name)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, mimeType)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CleanScan")
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                src.inputStream().use { input -> input.copyTo(out) }
            } ?: return@runCatching false
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val done = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
            }
            true
        }.getOrDefault(false)
        if (ok) savedCount++
    }
    return savedCount
}

private fun shareMultipleImageFiles(
    context: Context,
    filePaths: List<String>,
    mimeType: String,
) {
    val uris = ArrayList<Uri>()
    filePaths.forEach { path ->
        val f = File(path)
        if (f.exists()) {
            uris.add(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f))
        }
    }
    if (uris.isEmpty()) return
    val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = mimeType
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Exported Images"))
}
