package com.arijeet.cleanscan.feature.scanner

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arijeet.cleanscan.core.designsystem.adaptive.CleanScanWidthClass
import com.arijeet.cleanscan.core.designsystem.adaptive.rememberCleanScanWidthClass
import com.arijeet.cleanscan.core.designsystem.components.CleanScanAppIcon
import com.arijeet.cleanscan.core.designsystem.components.CleanScanHeaderTitle
import com.arijeet.cleanscan.core.designsystem.components.CleanScanPdfAppIcon
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveConnectedButtonGroup
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveDialogActionRow
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveFloatingNavBar
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveFloatingNavRail
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingFilterChip
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingLoader
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingTonalButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingTonalIconButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveNavItem
import com.arijeet.cleanscan.core.designsystem.components.ExpressivePrimaryButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveSwitch
import com.arijeet.cleanscan.core.designsystem.components.PrivacyTrustBadge
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanAccentPalette
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanMonoMetricStyle
import com.arijeet.cleanscan.core.designsystem.theme.LocalCleanScanColors
import com.arijeet.cleanscan.core.designsystem.theme.withTabularNumerals
import com.arijeet.cleanscan.core.domain.model.AppAccentColor
import com.arijeet.cleanscan.core.domain.model.AppPreferences
import com.arijeet.cleanscan.core.domain.model.Document
import com.arijeet.cleanscan.core.domain.model.FileSizeFormatter
import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import com.arijeet.cleanscan.core.domain.model.RedactionReport
import com.arijeet.cleanscan.core.domain.model.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ScannerTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    LIBRARY("Library", Icons.Outlined.Folder, Icons.Filled.Folder),
    REDACTOR("KYC Redact", Icons.Outlined.Shield, Icons.Filled.Shield),
    VAULT("Vault", Icons.Outlined.Lock, Icons.Filled.Lock),
    SETTINGS("Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private data class PendingStagedPdf(
    val tempPdfPath: String,
    val pageCount: Int,
    val ocrText: String,
    val suggestedName: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerShellRoute(
    pendingScannedPaths: List<String> = emptyList(),
    onConsumedScannedPaths: () -> Unit = {},
    onRequestDocumentScan: () -> Unit,
    onOpenPdfInStudio: (String) -> Unit,
    onOpenVaultPdfReadOnly: (tempPdfPath: String, title: String) -> Unit = { path, _ -> onOpenPdfInStudio(path) },
    onApplyPdfLauncherAlias: (pdfEnabled: Boolean) -> Unit,
    onRequestBiometricUnlock: (onUnlocked: () -> Unit) -> Unit,
    kycRedactContent: @Composable (() -> Unit)? = null,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val widthClass = rememberCleanScanWidthClass()
    var activeTab by rememberSaveable { mutableStateOf(ScannerTab.LIBRARY) }
    var vaultUnlocked by rememberSaveable { mutableStateOf(false) }
    var showAboutScreen by rememberSaveable { mutableStateOf(false) }
    var longPressedDoc by remember { mutableStateOf<Document?>(null) }
    var renamingDoc by remember { mutableStateOf<Document?>(null) }
    var renameInput by rememberSaveable { mutableStateOf("") }
    var pendingDeleteDocs by remember { mutableStateOf<List<Document>>(emptyList()) }
    var isBuildingStagedPdf by remember { mutableStateOf(false) }
    var buildingStagedPageCount by remember { mutableStateOf(0) }
    var pendingStagedPdf by remember { mutableStateOf<PendingStagedPdf?>(null) }
    var stagedFileNameInput by rememberSaveable { mutableStateOf("") }
    val uiScope = rememberCoroutineScope()

    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val vaultDocuments by viewModel.vaultDocuments.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val redactorState by viewModel.redactorState.collectAsStateWithLifecycle()

    val exportDir = File(context.filesDir, "documents").apply { mkdirs() }
    val vaultDir = File(context.noBackupFilesDir, "vault").apply { mkdirs() }

    // Helper: verifies backing file/URI still exists & wasn't moved/renamed externally; otherwise vanishes tile + Toast
    fun verifyOrVanish(doc: Document): Boolean {
        if (verifyDocumentExists(context, doc)) return true
        Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
        viewModel.removeMissingDocument(doc)
        return false
    }

    fun addDocumentToVaultSafely(doc: Document) {
        if (!verifyOrVanish(doc)) return
        if (doc.filePath.startsWith("content://")) {
            val tempDir = File(context.cacheDir, "vault_copy").apply { mkdirs() }
            val tempCopy = File(tempDir, "src_${System.currentTimeMillis()}.pdf")
            val copied = runCatching {
                context.contentResolver.openInputStream(Uri.parse(doc.filePath))?.use { input ->
                    tempCopy.outputStream().use { out -> input.copyTo(out) }
                }
                tempCopy.exists() && tempCopy.length() > 0L
            }.getOrDefault(false)
            if (copied) {
                viewModel.addLibraryDocumentToVault(
                    document = doc,
                    localReadablePath = tempCopy.absolutePath,
                    deleteTempAfter = true,
                    vaultDir = vaultDir,
                    onVaulted = { Toast.makeText(context, "Added to Vault", Toast.LENGTH_SHORT).show() },
                )
            } else {
                Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                viewModel.removeMissingDocument(doc)
            }
        } else {
            viewModel.addLibraryDocumentToVault(
                document = doc,
                localReadablePath = doc.filePath,
                deleteTempAfter = false,
                vaultDir = vaultDir,
                onVaulted = { Toast.makeText(context, "Added to Vault", Toast.LENGTH_SHORT).show() },
            )
        }
    }

    // SAF Save launcher for saving a copy of any Library item from its bottom-up details menu
    var savingLibraryDoc by remember { mutableStateOf<Document?>(null) }
    var saveLibraryFileName by rememberSaveable { mutableStateOf("") }
    var pendingSaveCopyDoc by remember { mutableStateOf<Document?>(null) }
    val saveLibraryCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri ->
        val srcDoc = pendingSaveCopyDoc
        pendingSaveCopyDoc = null
        if (targetUri != null && srcDoc != null) {
            val savedOk = runCatching {
                val inputStream = if (srcDoc.filePath.startsWith("content://")) {
                    context.contentResolver.openInputStream(Uri.parse(srcDoc.filePath))
                } else {
                    File(srcDoc.filePath).takeIf { it.exists() }?.inputStream()
                } ?: return@runCatching false
                inputStream.use { input ->
                    context.contentResolver.openOutputStream(targetUri)?.use { output ->
                        input.copyTo(output)
                        output.flush()
                        true
                    } ?: false
                }
            }.getOrDefault(false)
            if (savedOk) {
                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // SAF Save launcher for Scanned / Photo-Imported PDFs (save first -> store reference URI in DB)
    val saveStagedPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri ->
        val staged = pendingStagedPdf
        pendingStagedPdf = null
        if (staged != null) {
            val tempFile = File(staged.tempPdfPath)
            if (targetUri != null && tempFile.exists()) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        targetUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
                val written = runCatching {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        tempFile.inputStream().use { input -> input.copyTo(out) }
                        out.flush()
                        true
                    } ?: false
                }.getOrDefault(false)

                if (written) {
                    val savedName = resolveDisplayStem(context, targetUri) ?: staged.suggestedName
                    val sizeBytes = resolveUriSize(context, targetUri).takeIf { it > 0L } ?: tempFile.length()
                    viewModel.registerSavedPdfDocument(
                        storageUriOrPath = targetUri.toString(),
                        title = savedName,
                        sizeBytes = sizeBytes,
                        pageCount = staged.pageCount,
                        ocrText = staged.ocrText,
                        onSaved = {
                            Toast.makeText(context, "Imported as PDF", Toast.LENGTH_SHORT).show()
                        },
                    )
                    activeTab = ScannerTab.LIBRARY
                }
            }
            runCatching { tempFile.delete() }
        }
    }

    // Scanned pages from ML Kit Document Scanner -> show M3E morphing loader immediately, then transform into Save PDF popup
    LaunchedEffect(pendingScannedPaths) {
        if (pendingScannedPaths.isNotEmpty()) {
            val paths = pendingScannedPaths.toList()
            onConsumedScannedPaths()
            buildingStagedPageCount = paths.size
            isBuildingStagedPdf = true
            viewModel.stageImagesAsTempPdf(paths, context.cacheDir) { tempPdfPath, pageCount, ocrText ->
                val suggested = "CleanScan_${SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())}"
                stagedFileNameInput = suggested
                pendingStagedPdf = PendingStagedPdf(tempPdfPath, pageCount, ocrText, suggested)
                isBuildingStagedPdf = false
            }
        }
    }

    // Importing unlimited images -> show M3E morphing loader immediately while copying & building PDF, then transform into Save PDF popup
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            buildingStagedPageCount = uris.size
            isBuildingStagedPdf = true
            uiScope.launch {
                val tempPaths = withContext(Dispatchers.IO) {
                    val tempDir = File(context.cacheDir, "photo_import").apply { mkdirs() }
                    uris.mapIndexedNotNull { idx, uri ->
                        val dest = File(tempDir, "imp_${System.currentTimeMillis()}_$idx.jpg")
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                dest.outputStream().use { output -> input.copyTo(output) }
                            }
                            dest.absolutePath.takeIf { dest.exists() && dest.length() > 0L }
                        }.getOrNull()
                    }
                }
                if (tempPaths.isNotEmpty()) {
                    viewModel.stageImagesAsTempPdf(tempPaths, context.cacheDir) { tempPdfPath, pageCount, ocrText ->
                        val suggested = "CleanScan_${SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())}"
                        stagedFileNameInput = suggested
                        pendingStagedPdf = PendingStagedPdf(tempPdfPath, pageCount, ocrText, suggested)
                        isBuildingStagedPdf = false
                    }
                } else {
                    isBuildingStagedPdf = false
                    Toast.makeText(context, "Could not read selected images", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Importing an existing PDF -> persist storage URI reference directly in DB & show "Imported" toast
    val pdfImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }.onFailure {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            val stem = resolveDisplayStem(context, uri)
                ?: "CleanScan_${SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())}"
            val sizeBytes = resolveUriSize(context, uri).coerceAtLeast(1L)
            val pageCount = inspectPdfPageCount(context, uri.toString()).coerceAtLeast(1)
            viewModel.registerSavedPdfDocument(
                storageUriOrPath = uri.toString(),
                title = stem,
                sizeBytes = sizeBytes,
                pageCount = pageCount,
                onSaved = {
                    Toast.makeText(context, "Imported", Toast.LENGTH_SHORT).show()
                },
            )
            activeTab = ScannerTab.LIBRARY
        }
    }

    // Dedicated full-screen About page when opened from Settings
    if (showAboutScreen) {
        BackHandler { showAboutScreen = false }
        val appVersion = remember(context) {
            runCatching {
                val raw = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.1.0"
                raw.substringBefore(' ').substringBefore('(').trim().ifBlank { "0.1.0" }
            }.getOrDefault("0.1.0")
        }
        AboutCleanScanScreen(
            versionName = appVersion,
            onBack = { showAboutScreen = false },
            onOpenUrl = { url -> openBrowserUrl(context, url) },
        )
        return
    }

    var isLibrarySelectionMode by rememberSaveable { mutableStateOf(false) }
    var isFabMenuExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(activeTab) {
        if (activeTab != ScannerTab.LIBRARY) {
            isFabMenuExpanded = false
            isLibrarySelectionMode = false
        }
    }
    BackHandler(enabled = isFabMenuExpanded) {
        isFabMenuExpanded = false
    }

    val contentBody: @Composable (ScannerTab, Modifier) -> Unit = { tab, modifier ->
        Box(modifier = modifier) {
            when (tab) {
                ScannerTab.LIBRARY -> LibraryScreen(
                    documents = documents,
                    searchQuery = searchQuery,
                    widthClass = widthClass,
                    vaultEnabled = prefs.biometricVaultEnabled,
                    isSelectionMode = isLibrarySelectionMode,
                    onSelectionModeChange = { isLibrarySelectionMode = it },
                    onSearchChange = viewModel::updateSearchQuery,
                    onDocumentClick = { doc ->
                        if (verifyOrVanish(doc)) {
                            onOpenPdfInStudio(doc.filePath)
                        }
                    },
                    onDocumentLongPress = { doc ->
                        if (verifyOrVanish(doc)) {
                            longPressedDoc = doc
                        }
                    },
                    onAddToVault = { doc -> addDocumentToVaultSafely(doc) },
                    onShareDocuments = { docs ->
                        val validDocs = docs.filter { verifyOrVanish(it) }
                        if (validDocs.isNotEmpty()) {
                            shareDocumentPathsOrUris(context, validDocs.map { it.filePath })
                        }
                    },
                    onRequestDeleteDocuments = { docs -> pendingDeleteDocs = docs },
                )
                ScannerTab.REDACTOR -> if (kycRedactContent != null) {
                    kycRedactContent()
                } else {
                    KycRedactorScreen(
                        state = redactorState,
                        widthClass = widthClass,
                        onGoToLibrary = { activeTab = ScannerTab.LIBRARY },
                        onImportPhoto = {
                            photoPickerLauncher.launch(arrayOf("image/*"))
                        },
                        onModeChange = viewModel::setRedactionMode,
                        onAddBox = viewModel::addRedactionBox,
                        onConfirmCandidate = viewModel::confirmCandidate,
                        onUndo = viewModel::undoRedaction,
                        onRedo = viewModel::redoRedaction,
                        onWatermarkEnabled = viewModel::setWatermarkEnabled,
                        onWatermarkTextChange = viewModel::setWatermarkText,
                        onVerifyAndExport = { saveToVault ->
                            viewModel.exportRedactedCopy(exportDir, saveToVault)
                        },
                    )
                }
                ScannerTab.VAULT -> VaultScreen(
                    vaultLockEnabled = prefs.biometricVaultEnabled,
                    vaultUnlocked = vaultUnlocked,
                    vaultDocuments = vaultDocuments,
                    widthClass = widthClass,
                    loadThumbnailBytes = { doc -> viewModel.loadVaultThumbnailBytes(doc, context.cacheDir) },
                    onOpenSettings = { activeTab = ScannerTab.SETTINGS },
                    onUnlock = { onRequestBiometricUnlock { vaultUnlocked = true } },
                    onOpenVaultDoc = { doc ->
                        viewModel.prepareVaultPdfForViewer(doc, context.cacheDir) { tempPdfPath ->
                            onOpenVaultPdfReadOnly(tempPdfPath, doc.title)
                        }
                    },
                    onRemoveFromVault = { doc ->
                        viewModel.removeFromVault(doc, exportDir) {
                            Toast.makeText(context, "Removed from Vault", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDeleteVaultDoc = { doc -> pendingDeleteDocs = listOf(doc) },
                )
                ScannerTab.SETTINGS -> SettingsScreen(
                    prefs = prefs,
                    onThemeChange = viewModel::setThemePreference,
                    onDynamicColorChange = viewModel::setDynamicColorEnabled,
                    onAccentColorChange = viewModel::setAccentColor,
                    onAmoledChange = viewModel::setAmoledBlackEnabled,
                    onBiometricVaultChange = { enabled ->
                        if (!enabled) vaultUnlocked = false
                        viewModel.setBiometricVaultEnabled(enabled)
                    },
                    onPdfLauncherChange = { pdfOn ->
                        viewModel.setPdfLauncherEnabled(pdfOn)
                        onApplyPdfLauncherAlias(pdfOn)
                    },
                    onOpenAbout = { showAboutScreen = true },
                )
            }
        }
    }

    // Disable screenshots & screen recordings whenever the user is inside the unlocked Secure Vault
    val isInsideUnlockedVault = activeTab == ScannerTab.VAULT &&
        prefs.biometricVaultEnabled &&
        vaultUnlocked
    DisposableEffect(isInsideUnlockedVault) {
        val window = context.findHostActivity()?.window
        if (isInsideUnlockedVault) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (widthClass == CleanScanWidthClass.COMPACT) {
            val navItems = remember {
                ScannerTab.entries.map { tab ->
                    ExpressiveNavItem(
                        id = tab.name,
                        label = tab.label,
                        icon = tab.icon,
                        selectedIcon = tab.selectedIcon,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { CleanScanHeaderTitle() },
                            actions = {
                                PrivacyTrustBadge(
                                    text = "Offline",
                                    modifier = Modifier.padding(end = 12.dp),
                                )
                            },
                        )
                    },
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220))) togetherWith
                                fadeOut(tween(150))
                        },
                        label = "scanner_tab_transition",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding()),
                    ) { targetTab ->
                        contentBody(targetTab, Modifier.fillMaxSize())
                    }
                }

                // True floating overlay navbar — scrollable content passes smoothly behind it!
                ExpressiveFloatingNavBar(
                    items = navItems,
                    selectedId = activeTab.name,
                    onSelect = { item -> activeTab = ScannerTab.valueOf(item.id) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxSize(),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    val navItems = remember {
                        ScannerTab.entries.map { tab ->
                            ExpressiveNavItem(
                                id = tab.name,
                                label = tab.label,
                                icon = tab.icon,
                                selectedIcon = tab.selectedIcon,
                            )
                        }
                    }
                    ExpressiveFloatingNavRail(
                        items = navItems,
                        selectedId = activeTab.name,
                        onSelect = { item -> activeTab = ScannerTab.valueOf(item.id) },
                        header = { CleanScanAppIcon(size = 50.dp) },
                    )
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220))) togetherWith
                                fadeOut(tween(150))
                        },
                        label = "scanner_rail_tab_transition",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding(),
                    ) { targetTab ->
                        contentBody(targetTab, Modifier.fillMaxSize())
                    }
                }
            }
        }

        // Full-screen Library FAB scrim & floating menu overlay — covers TopAppBar, NavBar & NavRail
        // so tapping anywhere outside (including header or nav items) closes the menu first!
        if (activeTab == ScannerTab.LIBRARY) {
            val fabInteractionSource = remember { MutableInteractionSource() }
            val isFabPressed by fabInteractionSource.collectIsPressedAsState()
            val fabCornerRadius by animateDpAsState(
                targetValue = if (isFabPressed || isFabMenuExpanded) 14.dp else 28.dp,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = 420f,
                ),
                label = "m3e_fab_corner_morph",
            )
            val fabScale by animateFloatAsState(
                targetValue = if (isFabPressed) 0.92f else 1f,
                animationSpec = spring(
                    dampingRatio = 0.55f,
                    stiffness = 520f,
                ),
                label = "m3e_fab_press_scale",
            )
            val fabRotation by animateFloatAsState(
                targetValue = if (isFabMenuExpanded) 45f else 0f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = 380f,
                ),
                label = "fab_plus_cross_rotation",
            )

            AnimatedVisibility(
                visible = isFabMenuExpanded,
                enter = fadeIn(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(160)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.34f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { isFabMenuExpanded = false },
                )
            }

            val menuItems = remember {
                listOf(
                    Triple(Icons.Outlined.DocumentScanner, "Scan", 0),
                    Triple(Icons.Outlined.PictureAsPdf, "Import PDF", 1),
                    Triple(Icons.Outlined.PhotoLibrary, "Import Image", 2),
                    Triple(Icons.Outlined.SelectAll, "Select", 3),
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = if (widthClass == CleanScanWidthClass.COMPACT) 88.dp else 16.dp),
            ) {
                menuItems.forEachIndexed { idx, (icon, label, actionId) ->
                    val reverseIdx = (menuItems.lastIndex - idx).coerceAtLeast(0)
                    val enterDelay = reverseIdx * 38
                    val exitDelay = idx * 24
                    AnimatedVisibility(
                        visible = isFabMenuExpanded,
                        enter = fadeIn(tween(180, delayMillis = enterDelay)) +
                            scaleIn(
                                initialScale = 0.78f,
                                transformOrigin = TransformOrigin(1f, 0.85f),
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
                            ) +
                            slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            ),
                        exit = fadeOut(tween(130, delayMillis = exitDelay)) +
                            scaleOut(
                                targetScale = 0.82f,
                                transformOrigin = TransformOrigin(1f, 0.85f),
                                animationSpec = tween(140, delayMillis = exitDelay),
                            ) +
                            slideOutVertically(
                                targetOffsetY = { it / 3 },
                                animationSpec = tween(140, delayMillis = exitDelay),
                            ),
                    ) {
                        FabMenuPillItem(
                            icon = icon,
                            label = label,
                            onClick = {
                                isFabMenuExpanded = false
                                when (actionId) {
                                    0 -> onRequestDocumentScan()
                                    1 -> pdfImportLauncher.launch(arrayOf("application/pdf"))
                                    2 -> photoPickerLauncher.launch(arrayOf("image/*"))
                                    3 -> isLibrarySelectionMode = true
                                }
                            },
                        )
                    }
                }

                FloatingActionButton(
                    onClick = { isFabMenuExpanded = !isFabMenuExpanded },
                    interactionSource = fabInteractionSource,
                    shape = RoundedCornerShape(fabCornerRadius),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.graphicsLayer {
                        scaleX = fabScale
                        scaleY = fabScale
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = if (isFabMenuExpanded) "Close menu" else "Add document",
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer { rotationZ = fabRotation },
                    )
                }
            }
        }
    }

    // Unified M3E Morphing Loader ("Working on it...") -> Smoothly transforms into Save PDF Dialog
    if (isBuildingStagedPdf || pendingStagedPdf != null) {
        val staged = pendingStagedPdf
        AlertDialog(
            onDismissRequest = {
                if (!isBuildingStagedPdf && staged != null) {
                    runCatching { File(staged.tempPdfPath).delete() }
                    pendingStagedPdf = null
                }
            },
            title = {
                AnimatedContent(
                    targetState = staged != null,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "staged_dialog_title",
                ) { ready ->
                    Text(if (ready) "Save PDF" else "Working on it...")
                }
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth().animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))) {
                    AnimatedContent(
                        targetState = staged,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                                (fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)))
                        },
                        label = "staged_loader_to_save_morph",
                    ) { readyStaged ->
                        if (readyStaged == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                ExpressiveMorphingLoader(size = 76.dp)
                                Text(
                                    text = if (buildingStagedPageCount > 1) {
                                        "Processing $buildingStagedPageCount images into an offline PDF..."
                                    } else {
                                        "Preparing your offline PDF..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Choose a file name, then pick a folder in storage to save this ${readyStaged.pageCount}-page PDF.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = stagedFileNameInput,
                                    onValueChange = { stagedFileNameInput = it },
                                    label = { Text("File name") },
                                    suffix = { Text(".pdf") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = null,
            confirmButton = {
                if (staged != null) {
                    ExpressiveDialogActionRow(
                        dismissText = "Cancel",
                        onDismiss = {
                            runCatching { File(staged.tempPdfPath).delete() }
                            pendingStagedPdf = null
                        },
                        confirmText = "Save",
                        onConfirm = {
                            val stem = stagedFileNameInput
                                .replace(Regex("""[^\w\- ]"""), "_")
                                .trim()
                                .ifBlank { staged.suggestedName }
                            pendingStagedPdf = staged.copy(suggestedName = stem)
                            saveStagedPdfLauncher.launch("$stem.pdf")
                        },
                        confirmEnabled = stagedFileNameInput.isNotBlank(),
                    )
                }
            },
        )
    }

    // Long-Press Bottom-to-Up Sliding Details & Actions Sheet
    longPressedDoc?.let { doc ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val thumb = rememberDocumentThumbnail(context = context, pathOrUri = doc.filePath, isVaultLocked = doc.isVaultLocked, maxDim = 320)
        val createdLabel = remember(doc.createdAtEpochMs) {
            SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault()).format(Date(doc.createdAtEpochMs))
        }
        ModalBottomSheet(
            onDismissRequest = { longPressedDoc = null },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 72.dp, height = 92.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb,
                                contentDescription = doc.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            CleanScanPdfAppIcon(size = 40.dp)
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(doc.title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                        Text(
                            text = createdLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${doc.pageCount} page${if (doc.pageCount == 1) "" else "s"} · ${FileSizeFormatter.formatBytes(doc.sizeBytes)}",
                            style = CleanScanMonoMetricStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                ExpressivePrimaryButton(
                    text = "Edit in CleanScan PDF",
                    onClick = {
                        longPressedDoc = null
                        if (verifyOrVanish(doc)) {
                            onOpenPdfInStudio(doc.filePath)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ExpressiveMorphingTonalButton(
                        onClick = {
                            longPressedDoc = null
                            if (verifyOrVanish(doc)) {
                                saveLibraryFileName = doc.title
                                savingLibraryDoc = doc
                            }
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                    ExpressiveMorphingTonalButton(
                        onClick = {
                            longPressedDoc = null
                            renameInput = doc.title
                            renamingDoc = doc
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rename")
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ExpressiveMorphingTonalButton(
                        onClick = {
                            longPressedDoc = null
                            addDocumentToVaultSafely(doc)
                        },
                        enabled = prefs.biometricVaultEnabled,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Vault")
                    }
                    ExpressiveMorphingTonalButton(
                        onClick = {
                            longPressedDoc = null
                            if (verifyOrVanish(doc)) {
                                shareDocumentPathsOrUris(context, listOf(doc.filePath))
                            }
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }

                ExpressiveMorphingTonalButton(
                    onClick = {
                        longPressedDoc = null
                        pendingDeleteDocs = listOf(doc)
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Save Copy Dialog for Library Item -> opens Android Scoped Storage (SAF)
    savingLibraryDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { savingLibraryDoc = null },
            title = { Text("Save PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Confirm or edit the file name, then pick a destination folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = saveLibraryFileName,
                        onValueChange = { saveLibraryFileName = it },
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
                    onDismiss = { savingLibraryDoc = null },
                    confirmText = "Save",
                    onConfirm = {
                        val cleanStem = saveLibraryFileName
                            .replace(Regex("""[^\w\- ]"""), "_")
                            .trim()
                            .ifBlank { "CleanScan_Document" }
                        pendingSaveCopyDoc = doc
                        savingLibraryDoc = null
                        saveLibraryCopyLauncher.launch("$cleanStem.pdf")
                    },
                    confirmEnabled = saveLibraryFileName.isNotBlank(),
                )
            },
        )
    }

    // Rename Dialog (updates storage filename + DB record)
    renamingDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { renamingDoc = null },
            title = { Text("Rename PDF") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("New file name") },
                    suffix = { Text(".pdf") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = null,
            confirmButton = {
                ExpressiveDialogActionRow(
                    dismissText = "Cancel",
                    onDismiss = { renamingDoc = null },
                    confirmText = "Rename",
                    onConfirm = {
                        val newStem = renameInput.replace(Regex("""[^\w\- ]"""), "_").trim()
                        if (newStem.isNotBlank()) {
                            val updatedPath = renameStorageDocument(context, doc.filePath, newStem)
                            viewModel.renameDocument(doc, newStem, updatedPath ?: doc.filePath) {
                                Toast.makeText(context, "Renamed", Toast.LENGTH_SHORT).show()
                            }
                        }
                        renamingDoc = null
                    },
                    confirmEnabled = renameInput.isNotBlank(),
                )
            },
        )
    }

    // Delete Confirmation Dialog -> shows "Deleted" Toast on confirm
    if (pendingDeleteDocs.isNotEmpty()) {
        val count = pendingDeleteDocs.size
        AlertDialog(
            onDismissRequest = { pendingDeleteDocs = emptyList() },
            title = { Text(if (count == 1) "Delete document?" else "Delete $count documents?") },
            text = {
                Text(
                    if (count == 1) {
                        "\"${pendingDeleteDocs.first().title}\" will be permanently removed from your device."
                    } else {
                        "These $count selected documents will be permanently removed from your device."
                    },
                )
            },
            dismissButton = null,
            confirmButton = {
                ExpressiveDialogActionRow(
                    dismissText = "Cancel",
                    onDismiss = { pendingDeleteDocs = emptyList() },
                    confirmText = "Delete",
                    onConfirm = {
                        val toDelete = pendingDeleteDocs
                        pendingDeleteDocs = emptyList()
                        viewModel.deleteDocuments(toDelete) {
                            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                        }
                    },
                    isDestructive = true,
                )
            },
        )
    }

    // Before vs. After Anti-Leak Verifier Modal Sheet
    redactorState.lastReport?.let { report ->
        AntiLeakVerifierSheet(
            report = report,
            exportedPath = redactorState.lastExportedPath,
            onShare = { path -> shareLocalFile(context, path) },
            onDismiss = viewModel::dismissReport,
        )
    }

    // Decrypted Secure Vault Preview Sheet (RAM-only, zero decrypted files left on disk)
    redactorState.vaultPreviewBytes?.let { previewBytes ->
        VaultPreviewSheet(
            previewBytes = previewBytes,
            title = redactorState.vaultPreviewTitle ?: "Private Document",
            onDismiss = viewModel::closeVaultPreview,
        )
    }
}

private fun resolveDisplayStem(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val raw = cursor.getString(0) ?: return@use null
            val withoutExt = raw.substringBeforeLast('.')
            withoutExt.replace(Regex("""[^\w\- ]"""), "_").trim().take(48).ifBlank { null }
        } else {
            null
        }
    }
}.getOrNull()

private fun resolveUriSize(context: Context, uri: Uri): Long = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
    } ?: 0L
}.getOrDefault(0L)

private fun inspectPdfPageCount(context: Context, pathOrUri: String): Int = runCatching {
    val pfd = if (pathOrUri.startsWith("content://")) {
        context.contentResolver.openFileDescriptor(Uri.parse(pathOrUri), "r")
    } else {
        ParcelFileDescriptor.open(File(pathOrUri), ParcelFileDescriptor.MODE_READ_ONLY)
    } ?: return@runCatching 1
    pfd.use { fd ->
        PdfRenderer(fd).use { renderer -> renderer.pageCount.coerceAtLeast(1) }
    }
}.getOrDefault(1)

private fun verifyDocumentExists(context: Context, doc: Document): Boolean {
    if (doc.filePath.startsWith("content://")) {
        val uri = Uri.parse(doc.filePath)
        val readable = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
        if (!readable) return false
        val currentName = resolveDisplayStem(context, uri)
        if (currentName != null && !currentName.equals(doc.title, ignoreCase = true)) {
            return false
        }
        return true
    } else {
        val f = File(doc.filePath)
        return f.exists() && f.length() > 0L
    }
}

private fun renameStorageDocument(context: Context, pathOrUri: String, newStem: String): String? = runCatching {
    if (pathOrUri.startsWith("content://")) {
        val uri = Uri.parse(pathOrUri)
        val renamedUri = DocumentsContract.renameDocument(context.contentResolver, uri, "$newStem.pdf")
        if (renamedUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    renamedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            renamedUri.toString()
        } else {
            null
        }
    } else {
        val oldFile = File(pathOrUri)
        val parent = oldFile.parentFile ?: return@runCatching null
        val ext = oldFile.extension.ifBlank { "pdf" }
        val newFile = uniqueLocalFile(parent, newStem, ext)
        if (oldFile.renameTo(newFile)) newFile.absolutePath else null
    }
}.getOrNull()

private fun uniqueLocalFile(dir: File, stem: String, ext: String): File {
    var candidate = File(dir, "$stem.$ext")
    var idx = 2
    while (candidate.exists()) {
        candidate = File(dir, "${stem}_$idx.$ext")
        idx++
    }
    return candidate
}

private fun shareLocalFile(context: Context, path: String) {
    shareDocumentPathsOrUris(context, listOf(path))
}

private fun shareDocumentPathsOrUris(context: Context, pathsOrUris: List<String>) {
    val uris = ArrayList<Uri>()
    pathsOrUris.forEach { item ->
        if (item.startsWith("content://")) {
            uris += Uri.parse(item)
        } else {
            val file = File(item)
            if (file.exists()) {
                uris += FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }
    }
    if (uris.isEmpty()) return
    if (uris.size == 1) {
        val first = pathsOrUris.first()
        val mime = if (first.startsWith("content://") || first.endsWith(".pdf", ignoreCase = true)) {
            "application/pdf"
        } else {
            "image/jpeg"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Offline Copy"))
    } else {
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/pdf"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${uris.size} Documents"))
    }
}

private fun openBrowserUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

@Composable
private fun rememberDocumentThumbnail(
    context: Context,
    pathOrUri: String?,
    isVaultLocked: Boolean,
    maxDim: Int = 420,
): ImageBitmap? {
    val bmp by produceState<ImageBitmap?>(initialValue = null, pathOrUri, isVaultLocked, maxDim) {
        value = if (pathOrUri.isNullOrBlank() || isVaultLocked) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val isPdf = pathOrUri.startsWith("content://") || pathOrUri.endsWith(".pdf", ignoreCase = true)
                    if (isPdf) {
                        val pfd = if (pathOrUri.startsWith("content://")) {
                            context.contentResolver.openFileDescriptor(Uri.parse(pathOrUri), "r")
                        } else {
                            val f = File(pathOrUri)
                            if (!f.exists()) null else ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
                        } ?: return@runCatching null

                        pfd.use { fd ->
                            PdfRenderer(fd).use { renderer ->
                                if (renderer.pageCount <= 0) return@runCatching null
                                renderer.openPage(0).use { page ->
                                    val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                                    val w = maxDim.coerceIn(180, 640)
                                    val h = (w * aspect).toInt().coerceIn(180, 900)
                                    val rendered = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    rendered.eraseColor(android.graphics.Color.WHITE)
                                    page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    rendered.asImageBitmap()
                                }
                            }
                        }
                    } else {
                        val f = File(pathOrUri)
                        if (!f.exists()) return@runCatching null
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(pathOrUri, bounds)
                        var sample = 1
                        while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) {
                            sample *= 2
                        }
                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                        BitmapFactory.decodeFile(pathOrUri, opts)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
    }
    return bmp
}

@Composable
private fun rememberDownsampledBitmap(path: String?, maxDim: Int): ImageBitmap? {
    val bmp by produceState<ImageBitmap?>(initialValue = null, path, maxDim) {
        value = if (path.isNullOrBlank() || path.endsWith(".pdf", ignoreCase = true)) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(path)
                    if (!f.exists()) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(path, bounds)
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return bmp
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryScreen(
    documents: List<Document>,
    searchQuery: String,
    widthClass: CleanScanWidthClass,
    vaultEnabled: Boolean,
    isSelectionMode: Boolean,
    onSelectionModeChange: (Boolean) -> Unit,
    onSearchChange: (String) -> Unit,
    onDocumentClick: (Document) -> Unit,
    onDocumentLongPress: (Document) -> Unit,
    onAddToVault: (Document) -> Unit,
    onShareDocuments: (List<Document>) -> Unit,
    onRequestDeleteDocuments: (List<Document>) -> Unit,
) {
    var selectedFolder by rememberSaveable { mutableStateOf("All") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val folders = listOf("All", "Scans", "PDFs", "KYC IDs", "Redacted")
    val filteredDocs = remember(documents, selectedFolder) {
        if (selectedFolder == "All") documents else documents.filter { it.folder == selectedFolder }
    }

    LaunchedEffect(documents) {
        val validIds = documents.map { it.id }.toSet()
        if (selectedIds.any { it !in validIds }) {
            selectedIds = selectedIds.intersect(validIds)
        }
    }

    val selectedDocs = remember(filteredDocs, selectedIds) {
        filteredDocs.filter { it.id in selectedIds }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Expressive Library Header with live document count pill
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.displaySmall,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = "${filteredDocs.size} PDF${if (filteredDocs.size == 1) "" else "s"}",
                        style = CleanScanMonoMetricStyle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200))) togetherWith
                        fadeOut(tween(140))
                },
                label = "library_search_or_select_bar",
            ) { selecting ->
                if (selecting) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onSelectionModeChange(false)
                                        selectedIds = emptySet()
                                    },
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Exit selection")
                                }
                                Text(
                                    text = "${selectedDocs.size} selected",
                                    style = MaterialTheme.typography.titleMedium.withTabularNumerals(),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        selectedIds = if (selectedIds.size == filteredDocs.size) {
                                            emptySet()
                                        } else {
                                            filteredDocs.map { it.id }.toSet()
                                        }
                                    },
                                ) {
                                    Icon(Icons.Outlined.SelectAll, contentDescription = "Select all")
                                }
                                IconButton(
                                    onClick = {
                                        onShareDocuments(selectedDocs)
                                        onSelectionModeChange(false)
                                        selectedIds = emptySet()
                                    },
                                    enabled = selectedDocs.isNotEmpty(),
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share selected")
                                }
                                IconButton(
                                    onClick = {
                                        onRequestDeleteDocuments(selectedDocs)
                                        onSelectionModeChange(false)
                                        selectedIds = emptySet()
                                    },
                                    enabled = selectedDocs.isNotEmpty(),
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete selected",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "Search offline PDFs & OCR text",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(folders) { folder ->
                    ExpressiveMorphingFilterChip(
                        selected = selectedFolder == folder,
                        onClick = { selectedFolder = folder },
                        label = folder,
                    )
                }
            }

            if (filteredDocs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CleanScanAppIcon(size = 46.dp)
                            }
                        }
                        Text(
                            text = if (documents.isEmpty()) "Your offline library is ready" else "No PDFs in $selectedFolder",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Tap the + button below to scan a document, import a PDF, or convert photos into a PDF.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (widthClass == CleanScanWidthClass.COMPACT) 2 else 3),
                    contentPadding = PaddingValues(bottom = 172.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(filteredDocs, key = { it.id }) { doc ->
                        val isSelected = doc.id in selectedIds
                        DocumentCard(
                            document = doc,
                            isSelected = isSelected,
                            isMultiSelectMode = isSelectionMode,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                                } else {
                                    onDocumentClick(doc)
                                }
                            },
                            onLongClick = {
                                if (isSelectionMode) {
                                    selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                                } else {
                                    onDocumentLongPress(doc)
                                }
                            },
                            onAddToVault = { onAddToVault(doc) },
                            vaultEnabled = vaultEnabled,
                            onShare = { onShareDocuments(listOf(doc)) },
                            onDelete = { onRequestDeleteDocuments(listOf(doc)) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FabMenuPillItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 4.dp,
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentCard(
    document: Document,
    isSelected: Boolean = false,
    isMultiSelectMode: Boolean = false,
    vaultEnabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onAddToVault: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val thumb = rememberDocumentThumbnail(
        context = context,
        pathOrUri = document.filePath,
        isVaultLocked = document.isVaultLocked,
        maxDim = 420,
    )
    val cardInteraction = remember { MutableInteractionSource() }
    val isPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "doc_card_scale_${document.id}",
    )
    val cardShape = RoundedCornerShape(24.dp)

    Card(
        shape = cardShape,
        border = if (isSelected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        modifier = modifier
            .graphicsLayer(scaleX = cardScale, scaleY = cardScale)
            .clip(cardShape)
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Real PDF first-page thumbnail with floating tabular page/size pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb,
                        contentDescription = document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (document.isVaultLocked) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp),
                    )
                } else {
                    CleanScanPdfAppIcon(size = 44.dp)
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "${document.pageCount} page${if (document.pageCount == 1) "" else "s"} · ${FileSizeFormatter.formatBytes(document.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Check, contentDescription = "Selected", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 2. Title
            Text(
                text = document.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            // 3. Expressive circular filled action buttons (+ Vault, Share, Delete)
            if (!isMultiSelectMode && (onAddToVault != null || onShare != null || onDelete != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onAddToVault != null) {
                        ExpressiveMorphingTonalIconButton(
                            onClick = onAddToVault,
                            enabled = vaultEnabled,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Add to Vault",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    if (onShare != null) {
                        ExpressiveMorphingTonalIconButton(
                            onClick = onShare,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Share",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (onDelete != null) {
                        ExpressiveMorphingTonalIconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KycRedactorScreen(
    state: RedactorUiState,
    widthClass: CleanScanWidthClass,
    onGoToLibrary: () -> Unit,
    onImportPhoto: () -> Unit,
    onModeChange: (RedactionMode) -> Unit,
    onAddBox: (NormalizedRect) -> Unit,
    onConfirmCandidate: (com.arijeet.cleanscan.core.domain.model.SensitiveCandidate) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onWatermarkEnabled: (Boolean) -> Unit,
    onWatermarkTextChange: (String) -> Unit,
    onVerifyAndExport: (saveToVault: Boolean) -> Unit,
) {
    val semantic = LocalCleanScanColors.current
    val activeDoc = state.activeDocument
    val previewBitmap = rememberDownsampledBitmap(path = activeDoc?.filePath, maxDim = 1280)

    // Hide Solid Mask, Mosaic, Watermark, and Export controls completely when no document is loaded!
    if (activeDoc == null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Text("KYC Irreversible Redactor", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Select a document from Library or import a photo to bake permanent Solid Mask or Mosaic redactions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ExpressivePrimaryButton(
                        text = "Choose from Library",
                        onClick = onGoToLibrary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ExpressiveMorphingTonalButton(
                        onClick = onImportPhoto,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Import Photo")
                    }
                }
            }
        }
        return
    }

    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    val canvasPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = activeDoc.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(onClick = onUndo, enabled = state.undoStack.isNotEmpty()) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = state.redoStack.isNotEmpty()) {
                        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                    }
                }
            }

            // Preserve exact image aspect ratio (ZERO stretching!) and align 0f..1f drag box to the image frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    val imgRatio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
                    Box(
                        modifier = Modifier
                            .aspectRatio(imgRatio)
                            .pointerInput(activeDoc.id) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        dragStart = offset
                                        dragEnd = offset
                                    },
                                    onDrag = { change, _ ->
                                        dragEnd = change.position
                                    },
                                    onDragEnd = {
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
                                                onAddBox(rect)
                                            }
                                        }
                                        dragStart = null
                                        dragEnd = null
                                    },
                                )
                            },
                    ) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Document under redaction",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            state.boxes.forEach { box ->
                                val bx = box.bounds.left * size.width
                                val by = box.bounds.top * size.height
                                val bw = (box.bounds.right - box.bounds.left) * size.width
                                val bh = (box.bounds.bottom - box.bounds.top) * size.height
                                if (box.mode == RedactionMode.SOLID_MASK) {
                                    drawRect(
                                        color = semantic.redactBlack,
                                        topLeft = Offset(bx, by),
                                        size = Size(bw, bh),
                                    )
                                } else {
                                    val cell = 14f
                                    var cy = by
                                    var row = 0
                                    while (cy < by + bh) {
                                        var cx = bx
                                        var col = 0
                                        while (cx < bx + bw) {
                                            val cw = minOf(cell, bx + bw - cx)
                                            val ch = minOf(cell, by + bh - cy)
                                            drawRect(
                                                color = if ((row + col) % 2 == 0) Color(0xFF2B3432) else Color(0xFF5A6764),
                                                topLeft = Offset(cx, cy),
                                                size = Size(cw, ch),
                                            )
                                            cx += cell
                                            col++
                                        }
                                        cy += cell
                                        row++
                                    }
                                }
                            }

                            if (state.watermarkEnabled && state.watermarkText.isNotBlank()) {
                                rotate(degrees = -28f) {
                                    val step = size.height / 4f
                                    for (i in -2..6) {
                                        drawLine(
                                            color = Color(0x33006A60),
                                            start = Offset(-size.width, i * step),
                                            end = Offset(size.width * 2f, i * step),
                                            strokeWidth = 2f,
                                        )
                                    }
                                }
                            }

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
            }

            ExpressiveConnectedButtonGroup(
                options = listOf("Solid Mask", "Mosaic"),
                selectedIndex = if (state.selectedMode == RedactionMode.SOLID_MASK) 0 else 1,
                onSelect = { idx ->
                    onModeChange(if (idx == 0) RedactionMode.SOLID_MASK else RedactionMode.MOSAIC)
                },
            )
        }
    }

    val inspectorPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.candidates.isNotEmpty()) {
                Text("Detected Sensitive Data (Tap to Mask)", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.candidates, key = { it.id }) { candidate ->
                        AssistChip(
                            onClick = { onConfirmCandidate(candidate) },
                            leadingIcon = {
                                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("${candidate.kind.name}: ${candidate.maskedPreview}") },
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Purpose-Bound Tiled Watermark", style = MaterialTheme.typography.titleMedium)
                ExpressiveSwitch(checked = state.watermarkEnabled, onCheckedChange = onWatermarkEnabled)
            }

            if (state.watermarkEnabled) {
                OutlinedTextField(
                    value = state.watermarkText,
                    onValueChange = onWatermarkTextChange,
                    label = { Text("Watermark text") },
                    placeholder = { Text("e.g. For Hotel Check-in Only · Dec 2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            state.statusMessage?.let { msg ->
                Text(msg, style = CleanScanMonoMetricStyle, color = MaterialTheme.colorScheme.primary)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ExpressivePrimaryButton(
                    text = if (state.isProcessing) "Baking…" else "Verify & Export",
                    onClick = { onVerifyAndExport(false) },
                    enabled = !state.isProcessing,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = { onVerifyAndExport(true) },
                    enabled = !state.isProcessing,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Vault")
                }
            }
        }
    }

    if (widthClass == CleanScanWidthClass.EXPANDED) {
        Row(modifier = Modifier.fillMaxSize()) {
            canvasPane(Modifier.weight(1.3f).fillMaxHeight())
            Surface(
                modifier = Modifier.weight(0.7f).fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                inspectorPane(Modifier.fillMaxSize())
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            canvasPane(Modifier.weight(1f).fillMaxWidth())
            inspectorPane(Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AntiLeakVerifierSheet(
    report: RedactionReport,
    exportedPath: String?,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalCleanScanColors.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PrivacyTrustBadge(text = "Anti-Leak Verified · 0 Hidden Chars")

            Text(
                text = "Before vs. After Verification",
                style = MaterialTheme.typography.headlineMedium,
            )

            Surface(
                shape = MaterialTheme.shapes.large,
                color = semantic.verifiedPrivacyContainer,
                contentColor = semantic.onVerifiedPrivacyContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${report.originalHiddenCharCount} chars → ${report.finalHiddenCharCount} hidden chars",
                        style = CleanScanMonoMetricStyle,
                    )
                    Text(
                        text = "Output size: ${FileSizeFormatter.formatBytes(report.outputSizeBytes)}",
                        style = CleanScanMonoMetricStyle,
                    )
                    Text(
                        text = "SHA-256: ${report.outputSha256Hex.take(24)}…",
                        style = CleanScanMonoMetricStyle,
                    )
                }
            }

            Text("Stripped Metadata Tags", style = MaterialTheme.typography.titleMedium)
            report.strippedMetadataTags.forEach { tag ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = semantic.verifiedPrivacy,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(tag, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (exportedPath != null) {
                    ExpressivePrimaryButton(
                        text = "Share Redacted Copy",
                        onClick = { onShare(exportedPath) },
                        modifier = Modifier.weight(1f),
                    )
                }
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Done")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultPreviewSheet(
    previewBytes: ByteArray,
    title: String,
    onDismiss: () -> Unit,
) {
    val bmp = remember(previewBytes) {
        runCatching {
            BitmapFactory.decodeByteArray(previewBytes, 0, previewBytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrivacyTrustBadge(text = "Decrypted in RAM Only · Zero Cache Files")
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Private vault document preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            }
            ExpressivePrimaryButton(
                text = "Close & Clear Memory",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VaultScreen(
    vaultLockEnabled: Boolean,
    vaultUnlocked: Boolean,
    vaultDocuments: List<Document>,
    widthClass: CleanScanWidthClass,
    loadThumbnailBytes: suspend (Document) -> ByteArray?,
    onOpenSettings: () -> Unit,
    onUnlock: () -> Unit,
    onOpenVaultDoc: (Document) -> Unit,
    onRemoveFromVault: (Document) -> Unit,
    onDeleteVaultDoc: (Document) -> Unit,
) {
    if (!vaultLockEnabled || !vaultUnlocked || vaultDocuments.isEmpty()) {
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
                    when {
                        !vaultLockEnabled -> {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(56.dp),
                            )
                            Text("Secure Vault", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Enable Vault Lock in Settings to use this feature.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ExpressivePrimaryButton(
                                text = "Open Settings",
                                onClick = onOpenSettings,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        !vaultUnlocked -> {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp),
                            )
                            Text("Secure Vault Locked", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Private PDFs are encrypted locally with Android Keystore AES-256-GCM. Unlock with your biometric or device password.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ExpressivePrimaryButton(
                                text = "Unlock Vault",
                                onClick = onUnlock,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp),
                            )
                            Text("Secure Vault", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "No private PDFs stored in Vault yet. Add any private or sensitive PDF from Library, KYC Redact, or CleanScan PDF.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Expressive Unlocked Vault Header Banner
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Secure Vault",
                        style = MaterialTheme.typography.displaySmall,
                    )
                    PrivacyTrustBadge(text = "AES-256-GCM · Unlocked")
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = "${vaultDocuments.size} PDF${if (vaultDocuments.size == 1) "" else "s"}",
                        style = CleanScanMonoMetricStyle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(if (widthClass == CleanScanWidthClass.COMPACT) 2 else 3),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(vaultDocuments, key = { it.id }) { doc ->
                    VaultDocumentCard(
                        document = doc,
                        loadThumbnailBytes = loadThumbnailBytes,
                        onOpen = { onOpenVaultDoc(doc) },
                        onRemoveFromVault = { onRemoveFromVault(doc) },
                        onDelete = { onDeleteVaultDoc(doc) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultDocumentCard(
    document: Document,
    loadThumbnailBytes: suspend (Document) -> ByteArray?,
    onOpen: () -> Unit,
    onRemoveFromVault: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalCleanScanColors.current
    val thumb by produceState<ImageBitmap?>(initialValue = null, document.id, document.filePath) {
        val bytes = loadThumbnailBytes(document)
        value = if (bytes != null) {
            withContext(Dispatchers.Default) {
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
            }
        } else {
            null
        }
    }
    val cardShape = RoundedCornerShape(24.dp)

    Card(
        onClick = onOpen,
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Real decrypted-in-RAM PDF first-page thumbnail with emerald encrypted badge + size pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb!!,
                        contentDescription = document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CleanScanPdfAppIcon(size = 42.dp)
                }
                Surface(
                    shape = CircleShape,
                    color = semantic.verifiedPrivacyContainer,
                    contentColor = semantic.onVerifiedPrivacyContainer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Encrypted",
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "${document.pageCount} page${if (document.pageCount == 1) "" else "s"} · ${FileSizeFormatter.formatBytes(document.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Title
            Text(
                text = document.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            // Material 3 Expressive Pill Buttons: Restore + Delete (full-width, never truncated)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExpressiveMorphingTonalButton(
                    onClick = onRemoveFromVault,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                ExpressiveMorphingTonalButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    prefs: AppPreferences,
    onThemeChange: (ThemePreference) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentColorChange: (AppAccentColor) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onBiometricVaultChange: (Boolean) -> Unit,
    onPdfLauncherChange: (pdfEnabled: Boolean) -> Unit,
    onOpenAbout: () -> Unit,
) {
    val semantic = LocalCleanScanColors.current
    val isSystemDark = isSystemInDarkTheme()
    val isDarkEffective = when (prefs.themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemDark
    }
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val showAccentPicker = !supportsDynamicColor || !prefs.dynamicColorEnabled

    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val midShape = RoundedCornerShape(6.dp)
    val bottomShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Expressive Header
        Column(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = "Personalize your theme, vault security & studio shortcuts",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // --- SECTION 1: APPEARANCE (M3E Grouped Card Stack) ---
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsSectionLabel(text = "APPEARANCE")
            Spacer(modifier = Modifier.height(6.dp))

            // 1A. Theme Mode (Top item in group)
            Surface(
                shape = topShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SettingsIconBadge(
                            icon = when (prefs.themePreference) {
                                ThemePreference.SYSTEM -> Icons.Outlined.BrightnessAuto
                                ThemePreference.LIGHT -> Icons.Outlined.LightMode
                                ThemePreference.DARK -> Icons.Outlined.DarkMode
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = when (prefs.themePreference) {
                                    ThemePreference.SYSTEM -> "Matches your device light & dark schedule"
                                    ThemePreference.LIGHT -> "Always light mineral surfaces"
                                    ThemePreference.DARK -> "Always dark mineral surfaces"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    ExpressiveConnectedButtonGroup(
                        options = ThemePreference.entries.map {
                            it.name.lowercase().replaceFirstChar { c -> c.uppercase() }
                        },
                        selectedIndex = ThemePreference.entries.indexOf(prefs.themePreference),
                        onSelect = { idx -> onThemeChange(ThemePreference.entries[idx]) },
                    )
                }
            }

            // 1B. Monet Dynamic Color
            SettingsToggleRow(
                title = "Monet Dynamic Color",
                subtitle = if (supportsDynamicColor) {
                    "Adapt surfaces & accents to your wallpaper"
                } else {
                    "Requires Android 12+; pick a custom accent below"
                },
                icon = Icons.Outlined.ColorLens,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = midShape,
                checked = prefs.dynamicColorEnabled && supportsDynamicColor,
                enabled = supportsDynamicColor,
                onCheckedChange = onDynamicColorChange,
            )

            // 1C. Custom Accent Color (Unclipped 2x4 Expressive Grid)
            AnimatedVisibility(
                visible = showAccentPicker,
                enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    shape = midShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val selectedPalette = CleanScanAccentPalette.entries.getOrElse(prefs.accentColor.ordinal) {
                            CleanScanAccentPalette.MINERAL_TEAL
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Outlined.Palette,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text("Accent Color", style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Text(
                                    text = selectedPalette.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        // Balanced 2 rows x 4 columns so all 8 swatches are visible without horizontal clipping
                        AppAccentColor.entries.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                rowItems.forEach { accent ->
                                    val palette = CleanScanAccentPalette.entries[accent.ordinal]
                                    val isChosen = prefs.accentColor == accent
                                    val swatchScale by animateFloatAsState(
                                        targetValue = if (isChosen) 1.08f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                        label = "swatch_scale_${accent.name}",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .graphicsLayer(scaleX = swatchScale, scaleY = swatchScale)
                                            .clip(CircleShape)
                                            .then(
                                                if (isChosen) {
                                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(palette.swatchColor)
                                            .clickable { onAccentColorChange(accent) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isChosen) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = palette.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1D. AMOLED True Black (Bottom item in group)
            SettingsToggleRow(
                title = "AMOLED True Black",
                subtitle = if (isDarkEffective) {
                    "Uses pure black surfaces to save battery on OLED displays"
                } else {
                    "Available only when Dark theme or Dark system theme is active"
                },
                icon = Icons.Outlined.Contrast,
                iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                iconContentColor = MaterialTheme.colorScheme.onSurface,
                shape = bottomShape,
                checked = prefs.amoledBlackEnabled && isDarkEffective,
                enabled = isDarkEffective,
                onCheckedChange = onAmoledChange,
            )
        }

        // --- SECTION 2: SECURITY & STUDIO (M3E Grouped Card Stack) ---
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsSectionLabel(text = "SECURITY & LAUNCHERS")
            Spacer(modifier = Modifier.height(6.dp))

            SettingsToggleRow(
                title = "Secure Vault Lock",
                subtitle = "Protect private encrypted PDFs with biometric or device PIN",
                icon = Icons.Outlined.Lock,
                iconContainerColor = semantic.verifiedPrivacyContainer,
                iconContentColor = semantic.onVerifiedPrivacyContainer,
                shape = topShape,
                badgeText = if (prefs.biometricVaultEnabled) "Active" else "Off",
                checked = prefs.biometricVaultEnabled,
                onCheckedChange = onBiometricVaultChange,
            )

            SettingsToggleRow(
                title = "CleanScan PDF Launcher Icon",
                subtitle = "Add a separate home-screen icon for direct PDF editing",
                icon = Icons.Outlined.PictureAsPdf,
                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                iconContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = bottomShape,
                checked = prefs.pdfLauncherEnabled,
                onCheckedChange = onPdfLauncherChange,
            )
        }

        // --- SECTION 3: ABOUT HERO CARD ---
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSectionLabel(text = "ABOUT")
            Surface(
                onClick = onOpenAbout,
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CleanScanAppIcon(size = 40.dp)
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text("About CleanScan", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Free & open source · 0 Permissions · Developer links",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Open About",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.navigationBarsPadding().height(96.dp))
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.size(42.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(21.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutCleanScanScreen(
    versionName: String,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val semantic = LocalCleanScanColors.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    ExpressiveMorphingTonalIconButton(
                        onClick = onBack,
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Expressive Hero Card
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        modifier = Modifier.size(104.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CleanScanAppIcon(size = 80.dp)
                        }
                    }

                    Text(
                        text = "CleanScan",
                        style = MaterialTheme.typography.displaySmall,
                    )

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = "Version $versionName",
                            style = CleanScanMonoMetricStyle,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }

                    Text(
                        text = "Scan Offline. Redact Irreversibly. Edit PDFs Without Uploading a Single Byte.",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = semantic.verifiedPrivacyContainer,
                        contentColor = semantic.onVerifiedPrivacyContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Free & Open Source",
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "0 Permissions",
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "0 INTERNET",
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Text(
                text = "CleanScan is a 100% offline, free and open-source Android document scanner, irreversible KYC redactor, and full PDF studio — built with zero ads, zero trackers, and zero cloud uploads.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Selling Points
            val highlights = listOf(
                Triple(
                    Icons.Outlined.Shield,
                    "Zero Permissions · Zero INTERNET",
                    "Requests 0 runtime permissions (no Internet, Camera, Storage, or Notifications) — physically incapable of uploading your documents.",
                ),
                Triple(
                    Icons.Outlined.AutoFixHigh,
                    "Irreversible KYC Redaction",
                    "Solid Mask & Mosaic pixel baking (zero Gaussian blur) plus tiled purpose-bound watermarks.",
                ),
                Triple(
                    Icons.Outlined.PictureAsPdf,
                    "Offline CleanScan PDF Studio",
                    "Organize, merge, split, compress to target KB, make OCR-readable, select text on canvas, and flatten.",
                ),
                Triple(
                    Icons.Outlined.Lock,
                    "AES-256-GCM Biometric Vault",
                    "Encrypt sensitive IDs & PDFs locally inside Android Hardware Keystore behind biometric lock.",
                ),
                Triple(
                    Icons.Outlined.DocumentScanner,
                    "On-Device OCR & Instant Search",
                    "Bundled offline ML Kit text recognition indexed locally in Room FTS4.",
                ),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                highlights.forEach { (icon, title, desc) ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = semantic.verifiedPrivacyContainer,
                                contentColor = semantic.onVerifiedPrivacyContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // GitHub & Developer Website Action Buttons (M3E shape-morphing)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveMorphingButton(
                    onClick = { onOpenUrl("https://github.com/arijeetdas/CleanScan") },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 52.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_github),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("GitHub")
                }
                ExpressiveMorphingTonalButton(
                    onClick = { onOpenUrl("https://arijeetdas.in") },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 52.dp),
                ) {
                    Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Website")
                }
            }

            Text(
                text = "Crafted by Arijeet Das · Kolkata, India",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconContainerColor: Color,
    iconContentColor: Color,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.large,
    badgeText: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconContainerColor,
                contentColor = iconContentColor,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (badgeText != null) {
                        Surface(
                            shape = CircleShape,
                            color = if (checked) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = if (checked) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        }
    }
}
