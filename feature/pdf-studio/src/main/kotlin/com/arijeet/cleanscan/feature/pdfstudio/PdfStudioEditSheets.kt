package com.arijeet.cleanscan.feature.pdfstudio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Square
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.arijeet.cleanscan.core.designsystem.components.ExpressivePrimaryButton
import com.arijeet.cleanscan.core.designsystem.components.PrivacyTrustBadge
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanMonoMetricStyle
import com.arijeet.cleanscan.core.domain.model.PdfCropRect
import com.arijeet.cleanscan.core.domain.model.PdfFontFamily
import com.arijeet.cleanscan.core.domain.model.PdfShapeKind
import com.arijeet.cleanscan.core.domain.model.PdfSplitRangeParser
import com.arijeet.cleanscan.core.domain.model.PdfImageExportFormat
import com.arijeet.cleanscan.core.domain.model.ReadingMode
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import com.arijeet.cleanscan.core.domain.model.SplitParseResult
import java.io.File
import java.io.FileOutputStream

internal val EDIT_PALETTE_COLORS = listOf(
    0xFF111111L, // Ink Black
    0xFF006A60L, // Mineral Teal
    0xFF1565C0L, // Cobalt Blue
    0xFFD32F2FL, // Crimson Red
    0xFF2E7D32L, // Emerald Green
    0xFFE65100L, // Warm Amber
)

@Composable
internal fun EditPdfSheetContent(
    state: PdfStudioUiState,
    onAddTextClick: () -> Unit,
    onAddImageClick: () -> Unit,
    onAddShapeClick: () -> Unit,
    onStartFreehand: () -> Unit,
    onSignPdfClick: () -> Unit,
    onApplyCrop: (PdfCropRect, Boolean, Boolean) -> Unit,
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Annotate, 1 = Crop
    val curCrop = state.currentPageOverlay.crop ?: PdfCropRect()
    var cropLeft by remember(curCrop) { mutableFloatStateOf(curCrop.left) }
    var cropTop by remember(curCrop) { mutableFloatStateOf(curCrop.top) }
    var cropRight by remember(curCrop) { mutableFloatStateOf(curCrop.right) }
    var cropBottom by remember(curCrop) { mutableFloatStateOf(curCrop.bottom) }
    var applyCropToAll by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Edit PDF", style = MaterialTheme.typography.headlineSmall)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Annotate & Sign", "Crop PDF").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                ) {
                    Text(label)
                }
            }
        }

        if (subTab == 0) {
            Text(
                "Tap any added text, image, signature, or shape on the page to drag, resize, restyle, or delete.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                EditActionTile(
                    icon = Icons.Outlined.Title,
                    label = "Add Text",
                    onClick = onAddTextClick,
                    modifier = Modifier.weight(1f),
                )
                EditActionTile(
                    icon = Icons.Outlined.Image,
                    label = "Add Image",
                    onClick = onAddImageClick,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                EditActionTile(
                    icon = Icons.Outlined.Square,
                    label = "Add Shape",
                    onClick = onAddShapeClick,
                    modifier = Modifier.weight(1f),
                )
                EditActionTile(
                    icon = Icons.Outlined.Draw,
                    label = "Freehand",
                    onClick = onStartFreehand,
                    modifier = Modifier.weight(1f),
                )
            }
            ExpressivePrimaryButton(
                text = "Sign PDF (Handwritten Signature)",
                onClick = onSignPdfClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val liveCrop = PdfCropRect(cropLeft, cropTop, cropRight, cropBottom)
            val srcBytes: ByteArray? = state.currentItem?.sourcePageIndex
                ?.takeIf { it >= 0 }
                ?.let { state.pagePreviewsBySourceIndex[it] }
            val pageRot: Int = state.currentItem?.rotationDegrees ?: 0
            val previewBmp: Bitmap? = remember(srcBytes, pageRot) {
                srcBytes?.let { bytes ->
                    runCatching {
                        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                        val normRot = ((pageRot % 360) + 360) % 360
                        if (normRot == 0) {
                            raw
                        } else {
                            val m = Matrix().apply { postRotate(normRot.toFloat()) }
                            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                                if (it !== raw) raw.recycle()
                            }
                        }
                    }.getOrNull()
                }
            }
            val primaryColor = MaterialTheme.colorScheme.primary

            Text(
                "Live crop updates immediately on the page. Tap Save in the header when finished.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Live Cropped Page Preview right inside the Crop tab
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                if (previewBmp != null) {
                    val ratio = (previewBmp.width.toFloat() / previewBmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.4f, 2.4f)
                    Box(
                        modifier = Modifier
                            .height(160.dp)
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White),
                    ) {
                        Image(
                            bitmap = previewBmp.asImageBitmap(),
                            contentDescription = "Live crop preview",
                            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cl = liveCrop.left * size.width
                            val ct = liveCrop.top * size.height
                            val cr = liveCrop.right * size.width
                            val cb = liveCrop.bottom * size.height
                            if (liveCrop.isCropped) {
                                val veil = Color.Black.copy(alpha = 0.50f)
                                drawRect(veil, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, ct))
                                drawRect(veil, Offset(0f, cb), androidx.compose.ui.geometry.Size(size.width, size.height - cb))
                                drawRect(veil, Offset(0f, ct), androidx.compose.ui.geometry.Size(cl, cb - ct))
                                drawRect(veil, Offset(cr, ct), androidx.compose.ui.geometry.Size(size.width - cr, cb - ct))
                                drawRect(primaryColor, Offset(cl, ct), androidx.compose.ui.geometry.Size(cr - cl, cb - ct), style = Stroke(3.5f))
                            }
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = !liveCrop.isCropped,
                        onClick = {
                            cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                            onApplyCrop(PdfCropRect(0f, 0f, 1f, 1f), applyCropToAll, true)
                        },
                        label = { Text("No Crop") },
                    )
                }
                item {
                    FilterChip(
                        selected = liveCrop.left == 0.05f && liveCrop.top == 0.05f && liveCrop.right == 0.95f && liveCrop.bottom == 0.95f,
                        onClick = {
                            cropLeft = 0.05f; cropTop = 0.05f; cropRight = 0.95f; cropBottom = 0.95f
                            onApplyCrop(PdfCropRect(0.05f, 0.05f, 0.95f, 0.95f), applyCropToAll, true)
                        },
                        label = { Text("Trim 5%") },
                    )
                }
                item {
                    FilterChip(
                        selected = liveCrop.left == 0.10f && liveCrop.top == 0.10f && liveCrop.right == 0.90f && liveCrop.bottom == 0.90f,
                        onClick = {
                            cropLeft = 0.10f; cropTop = 0.10f; cropRight = 0.90f; cropBottom = 0.90f
                            onApplyCrop(PdfCropRect(0.10f, 0.10f, 0.90f, 0.90f), applyCropToAll, true)
                        },
                        label = { Text("Trim 10%") },
                    )
                }
            }

            CropSliderRow(
                label = "Top",
                value = cropTop,
                range = 0f..0.4f,
                onChange = {
                    cropTop = it
                    onApplyCrop(PdfCropRect(cropLeft, it, cropRight, cropBottom), applyCropToAll, false)
                },
                onFinished = {
                    onApplyCrop(PdfCropRect(cropLeft, cropTop, cropRight, cropBottom), applyCropToAll, true)
                },
            )
            CropSliderRow(
                label = "Bottom",
                value = 1f - cropBottom,
                range = 0f..0.4f,
                onChange = {
                    val nb = 1f - it
                    cropBottom = nb
                    onApplyCrop(PdfCropRect(cropLeft, cropTop, cropRight, nb), applyCropToAll, false)
                },
                onFinished = {
                    onApplyCrop(PdfCropRect(cropLeft, cropTop, cropRight, cropBottom), applyCropToAll, true)
                },
            )
            CropSliderRow(
                label = "Left",
                value = cropLeft,
                range = 0f..0.4f,
                onChange = {
                    cropLeft = it
                    onApplyCrop(PdfCropRect(it, cropTop, cropRight, cropBottom), applyCropToAll, false)
                },
                onFinished = {
                    onApplyCrop(PdfCropRect(cropLeft, cropTop, cropRight, cropBottom), applyCropToAll, true)
                },
            )
            CropSliderRow(
                label = "Right",
                value = 1f - cropRight,
                range = 0f..0.4f,
                onChange = {
                    val nr = 1f - it
                    cropRight = nr
                    onApplyCrop(PdfCropRect(cropLeft, cropTop, nr, cropBottom), applyCropToAll, false)
                },
                onFinished = {
                    onApplyCrop(PdfCropRect(cropLeft, cropTop, cropRight, cropBottom), applyCropToAll, true)
                },
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Apply to All Pages", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = applyCropToAll,
                    onCheckedChange = { checked ->
                        applyCropToAll = checked
                        onApplyCrop(PdfCropRect(cropLeft, cropTop, cropRight, cropBottom), checked, true)
                    },
                )
            }
        }
    }
}

@Composable
private fun CropSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(56.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            modifier = Modifier.weight(1f),
        )
        Text("${(value * 100).toInt()}%", style = CleanScanMonoMetricStyle, modifier = Modifier.width(40.dp))
    }
}

@Composable
private fun EditActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun OrganizeGroupedSheetContent(
    state: PdfStudioUiState,
    onGoToPage: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRotate: (Int) -> Unit,
    onDuplicate: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onInsertBlank: () -> Unit,
    onResetPages: () -> Unit,
    onSplitRangeGroups: (expr: String, separateFiles: Boolean) -> Unit,
    onSplitEveryN: (chunkSize: Int) -> Unit,
    onExtractCurrentPage: () -> Unit,
    onAddMergePdf: () -> Unit,
    onMoveMergeUp: (Int) -> Unit,
    onRemoveMerge: (Int) -> Unit,
    onExecuteMerge: () -> Unit,
) {
    val caps = state.capabilities
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Pages, 1 = Split, 2 = Merge
    var splitRangeInput by rememberSaveable { mutableStateOf("1-${state.livePageCount.coerceAtLeast(1)}") }
    var splitSeparateFiles by rememberSaveable { mutableStateOf(true) }
    var everyNInput by rememberSaveable { mutableStateOf("2") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Organize PDF", style = MaterialTheme.typography.headlineSmall)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Pages", "Split", "Merge").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    enabled = idx != 1 || caps.canSplit,
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                ) {
                    Text(label)
                }
            }
        }

        when (subTab) {
            0 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilledTonalButton(
                        onClick = onInsertBlank,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Blank Page")
                    }
                    FilledTonalButton(
                        onClick = onResetPages,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Reset Order")
                    }
                }
                if (!caps.canDeletePage) {
                    Text(
                        "Single-page PDF — duplicate or insert a page to enable reorder, delete, or split.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.organizerPages.forEachIndexed { idx, item ->
                    Card(
                        onClick = { onGoToPage(idx) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = if (idx == state.currentPageIndex) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (item.sourcePageIndex == -1) "Page ${idx + 1} (Blank)" else "Page ${idx + 1} (Orig #${item.sourcePageIndex + 1})",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                if (item.rotationDegrees != 0) {
                                    Text("${item.rotationDegrees}° rotated", style = CleanScanMonoMetricStyle)
                                }
                            }
                            Row {
                                if (caps.canReorderPages) {
                                    IconButton(onClick = { onMoveUp(idx) }, enabled = idx > 0, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveDown(idx) },
                                        enabled = idx < state.organizerPages.lastIndex,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Down", modifier = Modifier.size(18.dp))
                                    }
                                }
                                TextButton(onClick = { onRotate(idx) }) { Text("90°") }
                                TextButton(onClick = { onDuplicate(idx) }) { Text("+1") }
                                if (caps.canDeletePage) {
                                    IconButton(onClick = { onRemove(idx) }, modifier = Modifier.size(34.dp)) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete page",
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
            1 -> {
                if (!caps.canSplit) {
                    Text(
                        "Split PDF requires a multi-page document (at least 2 pages).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val parseResult = remember(splitRangeInput, state.livePageCount) {
                        PdfSplitRangeParser.parseRangeGroups(splitRangeInput, state.livePageCount)
                    }
                    FilledTonalButton(
                        onClick = onExtractCurrentPage,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Extract Current Page (Page ${state.currentPageIndex + 1})")
                    }
                    OutlinedTextField(
                        value = splitRangeInput,
                        onValueChange = { splitRangeInput = it },
                        label = { Text("Page ranges (e.g. 1-4, 5-8, 9-12)") },
                        isError = parseResult is SplitParseResult.Invalid,
                        supportingText = {
                            when (parseResult) {
                                is SplitParseResult.Valid -> {
                                    val count = if (splitSeparateFiles) parseResult.outputFileCount else 1
                                    Text("Creates $count PDF file${if (count == 1) "" else "s"}")
                                }
                                is SplitParseResult.Invalid -> Text(parseResult.reason)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save each range as separate PDF", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = splitSeparateFiles, onCheckedChange = { splitSeparateFiles = it })
                    }
                    ExpressivePrimaryButton(
                        text = "Split & Save",
                        onClick = { onSplitRangeGroups(splitRangeInput, splitSeparateFiles) },
                        enabled = parseResult is SplitParseResult.Valid,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val everyNVal = everyNInput.toIntOrNull() ?: 0
                    val everyNParse = remember(everyNVal, state.livePageCount) {
                        PdfSplitRangeParser.splitEveryN(state.livePageCount, everyNVal)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = everyNInput,
                            onValueChange = { everyNInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("Every N pages") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = { onSplitEveryN(everyNVal) },
                            enabled = everyNParse is SplitParseResult.Valid,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            val nFiles = (everyNParse as? SplitParseResult.Valid)?.outputFileCount
                            Text(if (nFiles != null) "Split ($nFiles)" else "Split")
                        }
                    }
                }
            }
            else -> {
                Text(
                    if (state.mergeQueuePaths.size < 2) {
                        "Add at least 2 PDFs to merge into one combined document."
                    } else {
                        "Drag/reorder your ${state.mergeQueuePaths.size} PDFs, then tap Merge & Save."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.mergeQueuePaths.forEachIndexed { idx, path ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${idx + 1}. ${File(path).name}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = { onMoveMergeUp(idx) }, enabled = idx > 0, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveMerge(idx) },
                                    enabled = state.mergeQueuePaths.size > 1,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onAddMergePdf,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add PDFs to Merge")
                }
                ExpressivePrimaryButton(
                    text = if (state.mergeQueuePaths.size < 2) "Add at least 2 PDFs" else "Merge & Save (${state.mergeQueuePaths.size} PDFs)",
                    onClick = onExecuteMerge,
                    enabled = state.mergeQueuePaths.size >= 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun ProtectGroupedSheetContent(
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
    onScrubMetadata: () -> Unit,
    onLockWithPassword: (String) -> Unit,
    onSaveUnlockedCopy: () -> Unit,
) {
    val caps = state.capabilities
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Redact, 1 = Stamp & Meta, 2 = Password
    var lockPassword by rememberSaveable { mutableStateOf("") }
    val stamps = listOf("", "APPROVED", "CONFIDENTIAL", "DRAFT", "VERIFIED")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Protect & Mark PDF", style = MaterialTheme.typography.headlineSmall)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Redact", "Stamp", "Password").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                ) {
                    Text(label)
                }
            }
        }

        when (subTab) {
            0 -> {
                PrivacyTrustBadge(text = "Irreversible Baking · Zero Gaussian Blur")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.selectedRedactionMode == RedactionMode.SOLID_MASK,
                        onClick = { onRedactionModeChange(RedactionMode.SOLID_MASK) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text("Solid Mask") }
                    SegmentedButton(
                        selected = state.selectedRedactionMode == RedactionMode.MOSAIC,
                        onClick = { onRedactionModeChange(RedactionMode.MOSAIC) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text("Mosaic") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = onStartSelectTextRedact,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) { Text("Select Text") }
                    FilledTonalButton(
                        onClick = onStartDrawRedact,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) { Text("Draw Shape") }
                }
                if (state.currentPageRedactionBoxes.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("${state.currentPageRedactionBoxes.size} mask(s) on this page", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onClearPageRedactions) { Text("Clear Page") }
                    }
                }
                ExpressivePrimaryButton(
                    text = if (state.isFlattened) "Flatten Active (Tap Save to Export)" else "Flatten Pages",
                    onClick = onApplyFlatten,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            1 -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Diagonal Watermark", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = state.flattenWatermarkEnabled, onCheckedChange = onWatermarkEnabled)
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
                    Switch(checked = state.flattenAddPageNumbers, onCheckedChange = onPageNumbersChange)
                }

                // Conditional Metadata Inspector & Scrubber
                if (caps.isMetadataClean) {
                    PrivacyTrustBadge(text = "Metadata Clean · 0 identifying tags")
                } else {
                    FilledTonalButton(
                        onClick = onScrubMetadata,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scrub Metadata (${caps.metadataTagCount} tag${if (caps.metadataTagCount == 1) "" else "s"} found)")
                    }
                }
            }
            else -> {
                // STRICT MUTUAL EXCLUSION: NEVER show Lock and Unlock side-by-side!
                if (caps.showPasswordLock) {
                    Text("Password Protect (Lock PDF)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Encrypts the PDF bytes on disk (RC4-128). External PDF readers will require this password.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = lockPassword,
                        onValueChange = { lockPassword = it },
                        label = { Text("Set password (min 3 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onLockWithPassword(lockPassword)
                            lockPassword = ""
                        },
                        enabled = lockPassword.length >= 3,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lock & Save Protected Copy")
                    }
                } else if (caps.showSaveUnlockedCopy) {
                    Text("Opened from Encrypted PDF", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "This PDF was unlocked temporarily for this session. Save a permanently unlocked copy without password protection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ExpressivePrimaryButton(
                        text = "Save Permanently Unlocked Copy",
                        onClick = onSaveUnlockedCopy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ConvertGroupedSheetContent(
    state: PdfStudioUiState,
    vaultEnabled: Boolean,
    onTargetKbChange: (Int) -> Unit,
    onGrayscaleChange: (Boolean) -> Unit,
    onCompress: () -> Unit,
    onConvertToPdfA: () -> Unit,
    onMakeOcrReadableChange: (Boolean) -> Unit,
    onExportTextTxt: () -> Unit,
    onExportToImages: (PdfImageExportFormat) -> Unit,
    onImagesToPdf: () -> Unit,
    onReadingModeChange: (ReadingMode) -> Unit,
    onOpenAnotherPdf: () -> Unit,
    onAddToVault: () -> Unit,
) {
    val caps = state.capabilities
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Optimize, 1 = Convert, 2 = View & Vault

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Optimize, Convert & View", style = MaterialTheme.typography.headlineSmall)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Optimize", "Convert", "View").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                ) {
                    Text(label)
                }
            }
        }

        when (subTab) {
            0 -> {
                val originalKb = ((state.metadata?.sizeBytes ?: 0L) / 1024L).toInt().coerceAtLeast(1)
                val canCompressBelowOriginal = originalKb > 20
                val maxTargetKb = (originalKb - 1).coerceAtLeast(16)
                val minTargetKb = minOf(16, maxTargetKb)
                val clampedTargetKb = state.targetCompressKb.coerceIn(minTargetKb, maxTargetKb)

                if (canCompressBelowOriginal && state.targetCompressKb != clampedTargetKb) {
                    androidx.compose.runtime.LaunchedEffect(maxTargetKb) {
                        onTargetKbChange(clampedTargetKb)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Target Max Size", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (canCompressBelowOriginal) "<= $clampedTargetKb KB (Orig: $originalKb KB)" else "Orig: $originalKb KB",
                        style = CleanScanMonoMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!canCompressBelowOriginal) {
                    PrivacyTrustBadge(text = "Already minimal ($originalKb KB) — no further compression needed")
                } else {
                    Slider(
                        value = clampedTargetKb.toFloat(),
                        onValueChange = { onTargetKbChange(it.toInt().coerceIn(minTargetKb, maxTargetKb)) },
                        valueRange = minTargetKb.toFloat()..maxTargetKb.toFloat(),
                    )
                    val presets = listOf(50, 100, 200, 300, 500, 1000).filter { it < originalKb }
                    if (presets.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { kb ->
                                FilterChip(
                                    selected = clampedTargetKb == kb,
                                    onClick = { onTargetKbChange(kb) },
                                    label = { Text("$kb KB") },
                                )
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Grayscale (Ink Saver)", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = state.compressGrayscale, onCheckedChange = onGrayscaleChange)
                }
                ExpressivePrimaryButton(
                    text = "Compress PDF Copy",
                    onClick = onCompress,
                    enabled = canCompressBelowOriginal,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            1 -> {
                FilledTonalButton(
                    onClick = onConvertToPdfA,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Convert to Archival PDF/A-1b")
                }
                FilledTonalButton(
                    onClick = onExportTextTxt,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.Title, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (caps.requiresOcrForTextExport) {
                            "Run Offline OCR & Export Text (.txt)"
                        } else {
                            "Export PDF Text (.txt)"
                        },
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Make PDF OCR-Readable", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (state.isAlreadyOcrReadable) {
                                "Already has text · Toggle to refresh via offline OCR on Save"
                            } else {
                                "Embeds an invisible searchable OCR text layer on Save"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = state.makeOcrReadable, onCheckedChange = onMakeOcrReadableChange)
                }
                var selectedImageFormat by rememberSaveable { mutableStateOf(PdfImageExportFormat.PNG) }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Export Pages as Images", style = MaterialTheme.typography.titleMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            PdfImageExportFormat.entries.forEachIndexed { idx, fmt ->
                                SegmentedButton(
                                    selected = selectedImageFormat == fmt,
                                    onClick = { selectedImageFormat = fmt },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = PdfImageExportFormat.entries.size,
                                    ),
                                ) {
                                    Text(fmt.label)
                                }
                            }
                        }
                        FilledTonalButton(
                            onClick = { onExportToImages(selectedImageFormat) },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export All Pages as ${selectedImageFormat.label}")
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onImagesToPdf,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create New PDF from Gallery Images")
                }
            }
            else -> {
                Text("Reading Mode", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReadingMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = state.readingMode == mode,
                            onClick = { onReadingModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = ReadingMode.entries.size),
                        ) {
                            Text(
                                when (mode) {
                                    ReadingMode.LIGHT -> "Light"
                                    ReadingMode.SEPIA -> "Sepia"
                                    ReadingMode.NIGHT_INVERT -> "Night"
                                },
                            )
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onOpenAnotherPdf,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Another PDF")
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
    }
}

@Composable
internal fun OperationResultContinuationSheet(
    result: PdfOperationResult,
    onOpenOutput: (String) -> Unit,
    onSaveCopyToDevice: (PdfOperationOutput) -> Unit,
    onShareOutput: (String) -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PrivacyTrustBadge(text = "Verified Offline · Saved to Library")
        Text(result.title, style = MaterialTheme.typography.headlineSmall)
        Text(
            result.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        result.outputs.forEach { output ->
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(output.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        text = "${output.pageCount} page${if (output.pageCount == 1) "" else "s"} · ${(output.sizeBytes / 1024L).coerceAtLeast(1)} KB",
                        style = CleanScanMonoMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FilledTonalButton(
                            onClick = { onOpenOutput(output.filePath) },
                            modifier = Modifier.weight(1f),
                        ) { Text("Open") }
                        FilledTonalButton(
                            onClick = { onSaveCopyToDevice(output) },
                            modifier = Modifier.weight(1f),
                        ) { Text("Save Copy") }
                        TextButton(onClick = { onShareOutput(output.filePath) }) { Text("Share") }
                    }
                }
            }
        }

        ExpressivePrimaryButton(
            text = "Done",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
internal fun AddOrEditTextDialog(
    initialText: String = "",
    initialSizeSp: Float = 18f,
    initialColorArgb: Long = 0xFF111111L,
    initialFont: PdfFontFamily = PdfFontFamily.SANS,
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (text: String, sizeSp: Float, colorArgb: Long, font: PdfFontFamily) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    var sizeSp by remember { mutableFloatStateOf(initialSizeSp) }
    var colorArgb by remember { mutableStateOf(initialColorArgb) }
    var font by remember { mutableStateOf(initialFont) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Text" else "Add Text to PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text content") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Size", style = MaterialTheme.typography.labelLarge)
                    Text("${sizeSp.toInt()} sp", style = CleanScanMonoMetricStyle)
                }
                Slider(value = sizeSp, onValueChange = { sizeSp = it }, valueRange = 10f..44f)

                Text("Font", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PdfFontFamily.entries.forEachIndexed { idx, ff ->
                        SegmentedButton(
                            selected = font == ff,
                            onClick = { font = ff },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = PdfFontFamily.entries.size),
                        ) {
                            Text(ff.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Text("Color", style = MaterialTheme.typography.labelLarge)
                ColorSwatchRow(selectedArgb = colorArgb, onSelect = { colorArgb = it })
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            FilledTonalButton(
                onClick = { onConfirm(text, sizeSp, colorArgb, font) },
                enabled = text.isNotBlank(),
            ) {
                Text(if (isEditing) "Update" else "Add")
            }
        },
    )
}

@Composable
internal fun AddShapeDialog(
    onDismiss: () -> Unit,
    onConfirm: (kind: PdfShapeKind, colorArgb: Long, strokePx: Float) -> Unit,
) {
    var kind by remember { mutableStateOf(PdfShapeKind.RECTANGLE) }
    var colorArgb by remember { mutableStateOf(0xFFD32F2FL) }
    var strokePx by remember { mutableFloatStateOf(5f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Shape") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PdfShapeKind.entries.forEachIndexed { idx, sk ->
                        SegmentedButton(
                            selected = kind == sk,
                            onClick = { kind = sk },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = PdfShapeKind.entries.size),
                        ) {
                            Text(
                                when (sk) {
                                    PdfShapeKind.RECTANGLE -> "Rect"
                                    PdfShapeKind.CIRCLE -> "Oval"
                                    PdfShapeKind.LINE -> "Line"
                                    PdfShapeKind.ARROW -> "Arrow"
                                },
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Stroke", style = MaterialTheme.typography.labelLarge)
                    Text("${strokePx.toInt()} px", style = CleanScanMonoMetricStyle)
                }
                Slider(value = strokePx, onValueChange = { strokePx = it }, valueRange = 2f..16f)
                ColorSwatchRow(selectedArgb = colorArgb, onSelect = { colorArgb = it })
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            FilledTonalButton(onClick = { onConfirm(kind, colorArgb, strokePx) }) {
                Text("Add Shape")
            }
        },
    )
}

@Composable
internal fun SignaturePadDialog(
    outputDir: File,
    onDismiss: () -> Unit,
    onSignatureSaved: (pngPath: String) -> Unit,
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var inkColorArgb by remember { mutableStateOf(0xFF111111L) }
    var padWidth by remember { mutableFloatStateOf(600f) }
    var padHeight by remember { mutableFloatStateOf(280f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Draw your signature below. It will be placed as a transparent overlay you can drag & resize.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    padWidth = size.width.toFloat().coerceAtLeast(1f)
                                    padHeight = size.height.toFloat().coerceAtLeast(1f)
                                    currentStroke = listOf(offset)
                                },
                                onDrag = { change, _ ->
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) {
                                        strokes.add(currentStroke)
                                    }
                                    currentStroke = emptyList()
                                },
                                onDragCancel = { currentStroke = emptyList() },
                            )
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val inkColor = Color(inkColorArgb)
                        (strokes + listOf(currentStroke)).forEach { pts ->
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                                }
                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorSwatchRow(
                        colors = listOf(0xFF111111L, 0xFF1565C0L, 0xFF006A60L),
                        selectedArgb = inkColorArgb,
                        onSelect = { inkColorArgb = it },
                    )
                    TextButton(onClick = { strokes.clear() }) { Text("Clear") }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    val bmpW = 720
                    val bmpH = (720 * (padHeight / padWidth.coerceAtLeast(1f))).toInt().coerceIn(220, 480)
                    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    val canvas = AndroidCanvas(bmp)
                    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = inkColorArgb.toInt()
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = 10f
                        strokeCap = AndroidPaint.Cap.ROUND
                        strokeJoin = AndroidPaint.Join.ROUND
                    }
                    val sx = bmpW / padWidth.coerceAtLeast(1f)
                    val sy = bmpH / padHeight.coerceAtLeast(1f)
                    strokes.forEach { pts ->
                        if (pts.size >= 2) {
                            val p = AndroidPath().apply {
                                moveTo(pts.first().x * sx, pts.first().y * sy)
                                for (i in 1 until pts.size) lineTo(pts[i].x * sx, pts[i].y * sy)
                            }
                            canvas.drawPath(p, paint)
                        }
                    }
                    outputDir.mkdirs()
                    val file = File(outputDir, "sig_${System.currentTimeMillis()}.png")
                    FileOutputStream(file).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    bmp.recycle()
                    onSignatureSaved(file.absolutePath)
                },
                enabled = strokes.isNotEmpty(),
            ) {
                Text("Place Signature")
            }
        },
    )
}

@Composable
internal fun ColorSwatchRow(
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    colors: List<Long> = EDIT_PALETTE_COLORS,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { argb ->
            val selected = selectedArgb == argb
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .then(
                        if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier,
                    )
                    .clickable { onSelect(argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun TextExportSaveDialog(
    initialFileName: String,
    extractedText: String,
    onDismiss: () -> Unit,
    onSaveToDevice: (fileName: String) -> Unit,
    onShareText: (fileName: String) -> Unit,
) {
    var fileName by rememberSaveable(initialFileName) { mutableStateOf(initialFileName) }
    val charCount = extractedText.length
    val lineCount = extractedText.lines().count { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Extracted Text (.txt)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrivacyTrustBadge(text = "$charCount chars · $lineCount lines extracted offline")
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("Text File Name") },
                    suffix = { Text(".txt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        val clean = fileName.trim().removeSuffix(".txt").ifBlank { "CleanScan_Text" }
                        onShareText("$clean.txt")
                    },
                ) {
                    Text("Share")
                }
                Button(
                    onClick = {
                        val clean = fileName.trim().removeSuffix(".txt").ifBlank { "CleanScan_Text" }
                        onSaveToDevice("$clean.txt")
                    },
                ) {
                    Text("Save .txt")
                }
            }
        },
    )
}

@Composable
internal fun ImageExportSaveSheet(
    result: ImageExportResult,
    onSaveAllToGallery: () -> Unit,
    onSaveSingleToDevice: (path: String, fileName: String, mimeType: String) -> Unit,
    onShareAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PrivacyTrustBadge(text = "${result.filePaths.size} ${result.format.label} Image(s) Ready")
        Text("Save Exported Images", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Save all pages straight to your device Gallery (Pictures/CleanScan) or export individual files.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ExpressivePrimaryButton(
            text = "Save All ${result.filePaths.size} ${result.format.label}s to Gallery",
            onClick = onSaveAllToGallery,
            modifier = Modifier.fillMaxWidth(),
        )

        FilledTonalButton(
            onClick = onShareAll,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share All Images")
        }

        result.filePaths.forEach { filePath ->
            val f = File(filePath)
            val kb = (f.length() / 1024L).coerceAtLeast(1)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text("${result.format.label} · $kb KB", style = CleanScanMonoMetricStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(
                        onClick = { onSaveSingleToDevice(filePath, f.name, result.format.mimeType) },
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save")
                    }
                }
            }
        }

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text("Done")
        }
    }
}
