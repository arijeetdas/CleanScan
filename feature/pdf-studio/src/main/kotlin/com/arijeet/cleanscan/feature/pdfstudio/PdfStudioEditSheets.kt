package com.arijeet.cleanscan.feature.pdfstudio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Rect as AndroidRect
import android.graphics.RectF as AndroidRectF
import android.provider.OpenableColumns
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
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
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Square
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveConnectedButtonGroup
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveDialogActionRow
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingFilterChip
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingTonalButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveMorphingTonalIconButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressivePrimaryButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveSwitch
import com.arijeet.cleanscan.core.designsystem.components.PrivacyTrustBadge
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanMonoMetricStyle
import com.arijeet.cleanscan.core.domain.model.FileSizeFormatter
import com.arijeet.cleanscan.core.domain.model.PdfCropRect
import com.arijeet.cleanscan.core.domain.model.PdfFontFamily
import com.arijeet.cleanscan.core.domain.model.PdfShapeKind
import com.arijeet.cleanscan.core.domain.model.PdfSplitRangeParser
import com.arijeet.cleanscan.core.domain.model.PdfImageExportFormat
import com.arijeet.cleanscan.core.domain.model.PdfUpscaleBudgetCalculator
import com.arijeet.cleanscan.core.domain.model.ReadingMode
import com.arijeet.cleanscan.core.domain.model.RedactionMode
import com.arijeet.cleanscan.core.domain.model.SignaturePreset
import com.arijeet.cleanscan.core.domain.model.SignaturePresetNameValidation
import com.arijeet.cleanscan.core.domain.model.SignaturePresetValidator
import com.arijeet.cleanscan.core.domain.model.SplitParseResult
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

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

        ExpressiveConnectedButtonGroup(
            options = listOf("Annotate & Sign", "Crop PDF"),
            selectedIndex = subTab,
            onSelect = { subTab = it },
        )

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
                text = "Sign PDF",
                onClick = onSignPdfClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val initialCrop = curCrop
            val liveCrop = PdfCropRect(cropLeft, cropTop, cropRight, cropBottom)
            val hasCropChanged = kotlin.math.abs(liveCrop.left - initialCrop.left) > 0.002f ||
                kotlin.math.abs(liveCrop.top - initialCrop.top) > 0.002f ||
                kotlin.math.abs(liveCrop.right - initialCrop.right) > 0.002f ||
                kotlin.math.abs(liveCrop.bottom - initialCrop.bottom) > 0.002f ||
                (applyCropToAll && liveCrop.isCropped)

            val srcBytes: ByteArray? = state.currentItem?.sourcePageIndex
                ?.takeIf { it >= 0 }
                ?.let { state.pagePreviewsBySourceIndex[it] }
            val imgPagePath: String? = state.currentItem?.imagePath
            val pageRot: Int = state.currentItem?.rotationDegrees ?: 0
            val previewBmp: Bitmap? = remember(srcBytes, imgPagePath, pageRot) {
                runCatching {
                    val raw = when {
                        srcBytes != null -> BitmapFactory.decodeByteArray(srcBytes, 0, srcBytes.size)
                        !imgPagePath.isNullOrBlank() -> BitmapFactory.decodeFile(imgPagePath)
                        else -> null
                    } ?: return@runCatching null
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
            val primaryColor = MaterialTheme.colorScheme.primary

            Text(
                "Drag corners or edges to crop directly on the page, or pick a preset below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Interactive Gallery-Style Visual Crop Canvas (No Sliders!)
            var dragTarget by remember { mutableStateOf(0) } // 1=TL, 2=TR, 3=BL, 4=BR, 5=T, 6=B, 7=L, 8=R, 9=MOVE
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                val ratio = if (previewBmp != null) {
                    (previewBmp.width.toFloat() / previewBmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 2.2f)
                } else {
                    595f / 842f
                }
                Box(
                    modifier = Modifier
                        .height(276.dp)
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val cl = cropLeft * w
                                    val ct = cropTop * h
                                    val cr = cropRight * w
                                    val cb = cropBottom * h
                                    val hit = 54f
                                    dragTarget = when {
                                        kotlin.math.hypot((offset.x - cl).toDouble(), (offset.y - ct).toDouble()) < hit -> 1
                                        kotlin.math.hypot((offset.x - cr).toDouble(), (offset.y - ct).toDouble()) < hit -> 2
                                        kotlin.math.hypot((offset.x - cl).toDouble(), (offset.y - cb).toDouble()) < hit -> 3
                                        kotlin.math.hypot((offset.x - cr).toDouble(), (offset.y - cb).toDouble()) < hit -> 4
                                        kotlin.math.abs(offset.y - ct) < hit && offset.x in cl..cr -> 5
                                        kotlin.math.abs(offset.y - cb) < hit && offset.x in cl..cr -> 6
                                        kotlin.math.abs(offset.x - cl) < hit && offset.y in ct..cb -> 7
                                        kotlin.math.abs(offset.x - cr) < hit && offset.y in ct..cb -> 8
                                        offset.x in cl..cr && offset.y in ct..cb -> 9
                                        else -> 0
                                    }
                                },
                                onDragEnd = { dragTarget = 0 },
                                onDragCancel = { dragTarget = 0 },
                                onDrag = { change, dragAmount ->
                                    if (dragTarget == 0) return@detectDragGestures
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val dx = dragAmount.x / w
                                    val dy = dragAmount.y / h
                                    val minGap = 0.15f
                                    when (dragTarget) {
                                        1 -> {
                                            cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minGap)
                                            cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minGap)
                                        }
                                        2 -> {
                                            cropRight = (cropRight + dx).coerceIn(cropLeft + minGap, 1f)
                                            cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minGap)
                                        }
                                        3 -> {
                                            cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minGap)
                                            cropBottom = (cropBottom + dy).coerceIn(cropTop + minGap, 1f)
                                        }
                                        4 -> {
                                            cropRight = (cropRight + dx).coerceIn(cropLeft + minGap, 1f)
                                            cropBottom = (cropBottom + dy).coerceIn(cropTop + minGap, 1f)
                                        }
                                        5 -> cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minGap)
                                        6 -> cropBottom = (cropBottom + dy).coerceIn(cropTop + minGap, 1f)
                                        7 -> cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minGap)
                                        8 -> cropRight = (cropRight + dx).coerceIn(cropLeft + minGap, 1f)
                                        9 -> {
                                            val bw = cropRight - cropLeft
                                            val bh = cropBottom - cropTop
                                            val nl = (cropLeft + dx).coerceIn(0f, 1f - bw)
                                            val nt = (cropTop + dy).coerceIn(0f, 1f - bh)
                                            cropLeft = nl
                                            cropRight = nl + bw
                                            cropTop = nt
                                            cropBottom = nt + bh
                                        }
                                    }
                                },
                            )
                        },
                ) {
                    if (previewBmp != null) {
                        Image(
                            bitmap = previewBmp.asImageBitmap(),
                            contentDescription = "Interactive crop canvas",
                            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cl = cropLeft * size.width
                        val ct = cropTop * size.height
                        val cr = cropRight * size.width
                        val cb = cropBottom * size.height
                        val cw = (cr - cl).coerceAtLeast(1f)
                        val ch = (cb - ct).coerceAtLeast(1f)

                        // Dark veil outside crop bounds
                        val veil = Color.Black.copy(alpha = 0.52f)
                        drawRect(veil, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, ct))
                        drawRect(veil, Offset(0f, cb), androidx.compose.ui.geometry.Size(size.width, size.height - cb))
                        drawRect(veil, Offset(0f, ct), androidx.compose.ui.geometry.Size(cl, ch))
                        drawRect(veil, Offset(cr, ct), androidx.compose.ui.geometry.Size(size.width - cr, ch))

                        // Rule-of-thirds interior guide lines
                        val gridColor = Color.White.copy(alpha = 0.45f)
                        for (k in 1..2) {
                            val gx = cl + cw * (k / 3f)
                            val gy = ct + ch * (k / 3f)
                            drawLine(gridColor, Offset(gx, ct), Offset(gx, cb), strokeWidth = 1.5f)
                            drawLine(gridColor, Offset(cl, gy), Offset(cr, gy), strokeWidth = 1.5f)
                        }

                        // Crop border
                        drawRect(primaryColor, Offset(cl, ct), androidx.compose.ui.geometry.Size(cw, ch), style = Stroke(3f))

                        // Gallery-style thick L-bracket corner handles
                        val arm = 24f
                        val thick = 7f
                        // Top-left
                        drawLine(Color.White, Offset(cl, ct), Offset(cl + arm, ct), strokeWidth = thick, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(cl, ct), Offset(cl, ct + arm), strokeWidth = thick, cap = StrokeCap.Round)
                        // Top-right
                        drawLine(Color.White, Offset(cr, ct), Offset(cr - arm, ct), strokeWidth = thick, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(cr, ct), Offset(cr, ct + arm), strokeWidth = thick, cap = StrokeCap.Round)
                        // Bottom-left
                        drawLine(Color.White, Offset(cl, cb), Offset(cl + arm, cb), strokeWidth = thick, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(cl, cb), Offset(cl, cb - arm), strokeWidth = thick, cap = StrokeCap.Round)
                        // Bottom-right
                        drawLine(Color.White, Offset(cr, cb), Offset(cr - arm, cb), strokeWidth = thick, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(cr, cb), Offset(cr, cb - arm), strokeWidth = thick, cap = StrokeCap.Round)

                        // Edge midpoint bars
                        val midBar = 18f
                        drawLine(primaryColor, Offset(cl + cw / 2f - midBar / 2f, ct), Offset(cl + cw / 2f + midBar / 2f, ct), strokeWidth = 6f, cap = StrokeCap.Round)
                        drawLine(primaryColor, Offset(cl + cw / 2f - midBar / 2f, cb), Offset(cl + cw / 2f + midBar / 2f, cb), strokeWidth = 6f, cap = StrokeCap.Round)
                        drawLine(primaryColor, Offset(cl, ct + ch / 2f - midBar / 2f), Offset(cl, ct + ch / 2f + midBar / 2f), strokeWidth = 6f, cap = StrokeCap.Round)
                        drawLine(primaryColor, Offset(cr, ct + ch / 2f - midBar / 2f), Offset(cr, ct + ch / 2f + midBar / 2f), strokeWidth = 6f, cap = StrokeCap.Round)
                    }
                }
            }

            // Preset chips: No Crop, Trim 5%, Trim 10%
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    ExpressiveMorphingFilterChip(
                        selected = !liveCrop.isCropped,
                        onClick = {
                            cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                        },
                        label = "No Crop",
                    )
                }
                item {
                    ExpressiveMorphingFilterChip(
                        selected = kotlin.math.abs(liveCrop.left - 0.05f) < 0.005f &&
                            kotlin.math.abs(liveCrop.top - 0.05f) < 0.005f &&
                            kotlin.math.abs(liveCrop.right - 0.95f) < 0.005f &&
                            kotlin.math.abs(liveCrop.bottom - 0.95f) < 0.005f,
                        onClick = {
                            cropLeft = 0.05f; cropTop = 0.05f; cropRight = 0.95f; cropBottom = 0.95f
                        },
                        label = "Trim 5%",
                    )
                }
                item {
                    ExpressiveMorphingFilterChip(
                        selected = kotlin.math.abs(liveCrop.left - 0.10f) < 0.005f &&
                            kotlin.math.abs(liveCrop.top - 0.10f) < 0.005f &&
                            kotlin.math.abs(liveCrop.right - 0.90f) < 0.005f &&
                            kotlin.math.abs(liveCrop.bottom - 0.90f) < 0.005f,
                        onClick = {
                            cropLeft = 0.10f; cropTop = 0.10f; cropRight = 0.90f; cropBottom = 0.90f
                        },
                        label = "Trim 10%",
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Apply to All Pages", style = MaterialTheme.typography.titleSmall)
                ExpressiveSwitch(
                    checked = applyCropToAll,
                    onCheckedChange = { applyCropToAll = it },
                )
            }

            ExpressivePrimaryButton(
                text = if (applyCropToAll) "Apply to All Pages" else "Apply",
                enabled = hasCropChanged,
                onClick = {
                    onApplyCrop(liveCrop, applyCropToAll, true)
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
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
    onRotateCcw: (Int) -> Unit,
    onRotateCw: (Int) -> Unit,
    onDuplicate: (Int) -> Unit,
    onRemoveByUid: (String) -> Unit,
    onInsertBlank: () -> Unit,
    onInsertFromImage: () -> Unit,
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

        ExpressiveConnectedButtonGroup(
            options = listOf("Pages", "Split", "Merge"),
            selectedIndex = subTab,
            onSelect = { subTab = it },
            itemEnabled = { idx -> idx != 1 || caps.canSplit },
        )

        when (subTab) {
            0 -> {
                var addPageMenuExpanded by remember { mutableStateOf(false) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ExpressiveMorphingTonalButton(
                            onClick = { addPageMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Page")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = addPageMenuExpanded,
                            onDismissRequest = { addPageMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Blank Page") },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    addPageMenuExpanded = false
                                    onInsertBlank()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("From Image") },
                                leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    addPageMenuExpanded = false
                                    onInsertFromImage()
                                },
                            )
                        }
                    }
                    ExpressiveMorphingTonalButton(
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
                val activeNonDeletingCount = state.organizerPages.count {
                    it.uid !in state.deletingPageUids && it.uid !in state.collapsingPageUids
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    state.organizerPages.forEachIndexed { idx, item ->
                        key(item.uid) {
                            val isDeleting = item.uid in state.deletingPageUids
                            val isCollapsing = item.uid in state.collapsingPageUids
                            val isSelected = idx == state.currentPageIndex
                            val containerColor by animateColorAsState(
                                targetValue = when {
                                    isDeleting -> MaterialTheme.colorScheme.error
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                animationSpec = tween(durationMillis = 220),
                                label = "org_card_bg_${item.uid}",
                            )
                            val borderColor by animateColorAsState(
                                targetValue = when {
                                    isDeleting -> MaterialTheme.colorScheme.error
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                },
                                animationSpec = tween(durationMillis = 220),
                                label = "org_card_border_${item.uid}",
                            )

                            AnimatedVisibility(
                                visible = !isCollapsing,
                                exit = shrinkVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.86f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                    shrinkTowards = Alignment.Top,
                                ) + fadeOut(animationSpec = tween(durationMillis = 240)),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Card(
                                        onClick = { if (!isDeleting) onGoToPage(idx) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(
                                            width = if (isSelected || isDeleting) 1.5.dp else 1.dp,
                                            color = borderColor,
                                        ),
                                        colors = CardDefaults.cardColors(containerColor = containerColor),
                                    ) {
                                        AnimatedContent(
                                            targetState = isDeleting,
                                            transitionSpec = {
                                                (fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                                                    fadeOut(tween(140))
                                            },
                                            label = "org_card_deleted_content_${item.uid}",
                                        ) { deleting ->
                                            if (deleting) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 104.dp)
                                                        .padding(horizontal = 16.dp, vertical = 18.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.onError.copy(alpha = 0.18f),
                                                        modifier = Modifier.size(38.dp),
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.DeleteOutline,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onError,
                                                                modifier = Modifier.size(20.dp),
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column {
                                                        Text(
                                                            text = "Deleted",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onError,
                                                        )
                                                        Text(
                                                            text = "Page ${idx + 1} removed",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onError.copy(alpha = 0.88f),
                                                        )
                                                    }
                                                }
                                            } else {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (isSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.secondaryContainer
                                                            },
                                                            modifier = Modifier.size(30.dp),
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = "${idx + 1}",
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isSelected) {
                                                                        MaterialTheme.colorScheme.onPrimary
                                                                    } else {
                                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                                    },
                                                                )
                                                            }
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "Page ${idx + 1}",
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                            )
                                                            Text(
                                                                text = when {
                                                                    !item.imagePath.isNullOrBlank() -> "Inserted image page"
                                                                    item.sourcePageIndex == -1 -> "Blank page"
                                                                    else -> "Original page #${item.sourcePageIndex + 1}"
                                                                },
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                        if (item.rotationDegrees != 0) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                            ) {
                                                                Text(
                                                                    text = "${item.rotationDegrees}°",
                                                                    style = CleanScanMonoMetricStyle,
                                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        if (caps.canReorderPages) {
                                                            ExpressiveMorphingTonalIconButton(
                                                                onClick = { onMoveUp(idx) },
                                                                enabled = idx > 0,
                                                                modifier = Modifier.size(38.dp),
                                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f),
                                                                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
                                                                ),
                                                            ) {
                                                                Icon(
                                                                    Icons.Outlined.ArrowUpward,
                                                                    contentDescription = "Move page up",
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            }
                                                            ExpressiveMorphingTonalIconButton(
                                                                onClick = { onMoveDown(idx) },
                                                                enabled = idx < state.organizerPages.lastIndex,
                                                                modifier = Modifier.size(38.dp),
                                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f),
                                                                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
                                                                ),
                                                            ) {
                                                                Icon(
                                                                    Icons.Outlined.ArrowDownward,
                                                                    contentDescription = "Move page down",
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            }
                                                        }
                                                        ExpressiveMorphingTonalButton(
                                                            onClick = { onRotateCcw(idx) },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(38.dp),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            ),
                                                        ) {
                                                            Icon(
                                                                Icons.AutoMirrored.Outlined.RotateLeft,
                                                                contentDescription = "Rotate 90 degrees counter-clockwise",
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("90°", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                        }
                                                        ExpressiveMorphingTonalButton(
                                                            onClick = { onRotateCw(idx) },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(38.dp),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            ),
                                                        ) {
                                                            Icon(
                                                                Icons.AutoMirrored.Outlined.RotateRight,
                                                                contentDescription = "Rotate 90 degrees clockwise",
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("90°", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                        }
                                                        ExpressiveMorphingTonalButton(
                                                            onClick = { onDuplicate(idx) },
                                                            modifier = Modifier
                                                                .width(44.dp)
                                                                .height(38.dp),
                                                            contentPadding = PaddingValues(0.dp),
                                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            ),
                                                        ) {
                                                            Text("+1", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                        }
                                                        if (caps.canDeletePage) {
                                                            ExpressiveMorphingTonalIconButton(
                                                                onClick = { onRemoveByUid(item.uid) },
                                                                enabled = activeNonDeletingCount > 1,
                                                                modifier = Modifier.size(38.dp),
                                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                                ),
                                                            ) {
                                                                Icon(
                                                                    Icons.Outlined.DeleteOutline,
                                                                    contentDescription = "Delete page",
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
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
                        ExpressiveSwitch(checked = splitSeparateFiles, onCheckedChange = { splitSeparateFiles = it })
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

        ExpressiveConnectedButtonGroup(
            options = listOf("Redact", "Stamp", "Password"),
            selectedIndex = subTab,
            onSelect = { subTab = it },
        )

        when (subTab) {
            0 -> {
                PrivacyTrustBadge(text = "Irreversible Baking · Zero Gaussian Blur")
                ExpressiveConnectedButtonGroup(
                    options = listOf("Solid Mask", "Mosaic"),
                    selectedIndex = if (state.selectedRedactionMode == RedactionMode.SOLID_MASK) 0 else 1,
                    onSelect = { idx ->
                        onRedactionModeChange(if (idx == 0) RedactionMode.SOLID_MASK else RedactionMode.MOSAIC)
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ExpressiveMorphingTonalButton(
                        onClick = onStartSelectTextRedact,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) { Text("Select Text") }
                    ExpressiveMorphingTonalButton(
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
                        ExpressiveMorphingFilterChip(
                            selected = state.flattenStamp == stamp,
                            onClick = { onStampChange(stamp) },
                            label = if (stamp.isEmpty()) "None" else stamp,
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
                    ExpressiveMorphingButton(
                        onClick = {
                            onLockWithPassword(lockPassword)
                            lockPassword = ""
                        },
                        enabled = lockPassword.length >= 3,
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
    onCompressEnabledChange: (Boolean) -> Unit,
    onTargetKbChange: (Int) -> Unit,
    onGrayscaleChange: (Boolean) -> Unit,
    onUpscaleEnabledChange: (Boolean) -> Unit,
    onUpscaleFactorChange: (Float) -> Unit,
    onCompress: () -> Unit,
    onConvertToPdfA: () -> Unit,
    onMakeOcrReadableChange: (Boolean) -> Unit,
    onExportTextTxt: () -> Unit,
    onExportToImages: (PdfImageExportFormat) -> Unit,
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

        ExpressiveConnectedButtonGroup(
            options = listOf("Optimize", "Convert", "View"),
            selectedIndex = subTab,
            onSelect = { subTab = it },
        )

        when (subTab) {
            0 -> {
                val originalBytes = state.metadata?.sizeBytes ?: 0L
                val originalKb = (originalBytes / 1024L).toInt().coerceAtLeast(1)
                val maxSliderKb = PdfUpscaleBudgetCalculator.maxTargetSizeSliderKb(
                    originalSizeBytes = originalBytes,
                    pageCount = state.livePageCount.coerceAtLeast(1),
                )
                val minTargetKb = 16
                val clampedTargetKb = state.targetCompressKb.coerceIn(minTargetKb, maxSliderKb)
                val budget = state.upscaleBudget
                val effectiveUpscaleOn = state.upscaleEnabled && budget.canUpscaleWithinLimit
                val canCompressBelowOriginal = state.compressEnabled && clampedTargetKb < originalKb

                if (state.targetCompressKb != clampedTargetKb) {
                    androidx.compose.runtime.LaunchedEffect(clampedTargetKb) {
                        onTargetKbChange(clampedTargetKb)
                    }
                }

                // Target Max Size (Compress) card with enable/disable toggle
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (state.compressEnabled) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (state.compressEnabled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Target Max Size",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (state.compressEnabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                    },
                                )
                                val origLabel = FileSizeFormatter.formatBytes(originalBytes)
                                val targetLabel = FileSizeFormatter.formatKb(clampedTargetKb)
                                Text(
                                    text = if (state.compressEnabled) {
                                        "<= $targetLabel (Orig: $origLabel)"
                                    } else {
                                        "Disabled · No file size limit (Orig: $origLabel)"
                                    },
                                    style = CleanScanMonoMetricStyle,
                                    color = if (state.compressEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    },
                                )
                            }
                            ExpressiveSwitch(
                                checked = state.compressEnabled,
                                onCheckedChange = onCompressEnabledChange,
                            )
                        }
                        Slider(
                            value = clampedTargetKb.toFloat(),
                            onValueChange = { onTargetKbChange(it.toInt().coerceIn(minTargetKb, maxSliderKb)) },
                            valueRange = minTargetKb.toFloat()..maxSliderKb.toFloat(),
                            enabled = state.compressEnabled,
                        )
                        val rawPresets = listOf(100, 200, 500, 1024, 2048, 5120)
                        val presets = rawPresets.filter { it in minTargetKb..maxSliderKb }
                        if (presets.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(presets) { kb ->
                                    val label = FileSizeFormatter.formatKb(kb)
                                    ExpressiveMorphingFilterChip(
                                        selected = state.compressEnabled && clampedTargetKb == kb,
                                        onClick = { onTargetKbChange(kb) },
                                        enabled = state.compressEnabled,
                                        label = label,
                                    )
                                }
                            }
                        }
                    }
                }

                // Upscale PDF card — unconstrained when compression is OFF, strictly coupled when compression is ON
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (budget.canUpscaleWithinLimit) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (effectiveUpscaleOn) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Upscale PDF",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (budget.canUpscaleWithinLimit) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                    },
                                )
                                Text(
                                    text = if (state.compressEnabled) {
                                        "Enhance resolution & sharpness within max size"
                                    } else {
                                        "Enhance resolution & sharpness (unconstrained)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (budget.canUpscaleWithinLimit) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    },
                                )
                            }
                            ExpressiveSwitch(
                                checked = effectiveUpscaleOn,
                                onCheckedChange = onUpscaleEnabledChange,
                                enabled = budget.canUpscaleWithinLimit,
                            )
                        }

                        val sliderValue = if (budget.canUpscaleWithinLimit) {
                            state.upscaleFactor.coerceIn(
                                PdfUpscaleBudgetCalculator.MIN_UPSCALE_FACTOR,
                                PdfUpscaleBudgetCalculator.MAX_UPSCALE_FACTOR,
                            )
                        } else {
                            PdfUpscaleBudgetCalculator.MIN_UPSCALE_FACTOR
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Upscale Quality",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (effectiveUpscaleOn) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                },
                            )
                            Text(
                                text = when {
                                    !budget.canUpscaleWithinLimit -> "Exceeds ${FileSizeFormatter.formatKb(clampedTargetKb)} limit"
                                    !state.compressEnabled -> {
                                        val eff = String.format(java.util.Locale.US, "%.2fx", budget.effectiveUpscaleFactor)
                                        "$eff (No limit)"
                                    }
                                    else -> {
                                        val eff = String.format(java.util.Locale.US, "%.2fx", budget.effectiveUpscaleFactor)
                                        val cap = String.format(java.util.Locale.US, "%.2fx", budget.maxAllowedUpscaleFactor)
                                        "$eff (Max $cap)"
                                    }
                                },
                                style = CleanScanMonoMetricStyle,
                                color = if (!budget.canUpscaleWithinLimit) {
                                    MaterialTheme.colorScheme.error
                                } else if (effectiveUpscaleOn) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        Slider(
                            value = sliderValue,
                            onValueChange = { onUpscaleFactorChange(it) },
                            valueRange = PdfUpscaleBudgetCalculator.MIN_UPSCALE_FACTOR..PdfUpscaleBudgetCalculator.MAX_UPSCALE_FACTOR,
                            enabled = effectiveUpscaleOn,
                        )
                        Text(
                            text = budget.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!budget.canUpscaleWithinLimit || budget.isCappedByTargetSize) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Grayscale (Ink Saver)", style = MaterialTheme.typography.titleMedium)
                    ExpressiveSwitch(checked = state.compressGrayscale, onCheckedChange = onGrayscaleChange)
                }
                val actionEnabled = effectiveUpscaleOn || canCompressBelowOriginal || state.compressGrayscale
                val actionLabel = when {
                    effectiveUpscaleOn && state.compressEnabled -> "Upscale & Compress PDF Copy"
                    effectiveUpscaleOn -> "Upscale PDF Copy"
                    state.compressEnabled -> "Compress PDF Copy"
                    state.compressGrayscale -> "Save Grayscale PDF Copy"
                    else -> "Enable Compress, Upscale, or Grayscale"
                }
                ExpressivePrimaryButton(
                    text = actionLabel,
                    onClick = onCompress,
                    enabled = actionEnabled,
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
                    ExpressiveSwitch(checked = state.makeOcrReadable, onCheckedChange = onMakeOcrReadableChange)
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
                        ExpressiveConnectedButtonGroup(
                            options = PdfImageExportFormat.entries.map { it.label },
                            selectedIndex = PdfImageExportFormat.entries.indexOf(selectedImageFormat),
                            onSelect = { idx -> selectedImageFormat = PdfImageExportFormat.entries[idx] },
                        )
                        ExpressiveMorphingTonalButton(
                            onClick = { onExportToImages(selectedImageFormat) },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export All Pages as ${selectedImageFormat.label}")
                        }
                    }
                }
            }
            else -> {
                Text("Reading Mode", style = MaterialTheme.typography.titleMedium)
                ExpressiveConnectedButtonGroup(
                    options = listOf("Light", "Sepia", "Night"),
                    selectedIndex = ReadingMode.entries.indexOf(state.readingMode),
                    onSelect = { idx -> onReadingModeChange(ReadingMode.entries[idx]) },
                )
                ExpressiveMorphingTonalButton(
                    onClick = onOpenAnotherPdf,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Another PDF")
                }
                ExpressiveMorphingButton(
                    onClick = onAddToVault,
                    enabled = vaultEnabled,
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
                        text = "${output.pageCount} page${if (output.pageCount == 1) "" else "s"} · ${FileSizeFormatter.formatBytes(output.sizeBytes)}",
                        style = CleanScanMonoMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ExpressiveMorphingTonalButton(
                            onClick = { onOpenOutput(output.filePath) },
                            modifier = Modifier.weight(1f),
                        ) { Text("Open") }
                        ExpressiveMorphingTonalButton(
                            onClick = { onSaveCopyToDevice(output) },
                            modifier = Modifier.weight(1f),
                        ) { Text("Save Copy") }
                        ExpressiveMorphingTonalButton(
                            onClick = { onShareOutput(output.filePath) },
                        ) { Text("Share") }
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
                ExpressiveConnectedButtonGroup(
                    options = PdfFontFamily.entries.map {
                        it.name.lowercase().replaceFirstChar { c -> c.uppercase() }
                    },
                    selectedIndex = PdfFontFamily.entries.indexOf(font),
                    onSelect = { idx -> font = PdfFontFamily.entries[idx] },
                )

                Text("Color", style = MaterialTheme.typography.labelLarge)
                ColorSwatchRow(selectedArgb = colorArgb, onSelect = { colorArgb = it })
            }
        },
        dismissButton = null,
        confirmButton = {
            ExpressiveDialogActionRow(
                dismissText = "Cancel",
                onDismiss = onDismiss,
                confirmText = if (isEditing) "Update" else "Add",
                onConfirm = { onConfirm(text, sizeSp, colorArgb, font) },
                confirmEnabled = text.isNotBlank(),
            )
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
                ExpressiveConnectedButtonGroup(
                    options = listOf("Rect", "Oval", "Line", "Arrow"),
                    selectedIndex = PdfShapeKind.entries.indexOf(kind),
                    onSelect = { idx -> kind = PdfShapeKind.entries[idx] },
                )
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
        dismissButton = null,
        confirmButton = {
            ExpressiveDialogActionRow(
                dismissText = "Cancel",
                onDismiss = onDismiss,
                confirmText = "Add Shape",
                onConfirm = { onConfirm(kind, colorArgb, strokePx) },
            )
        },
    )
}

@Composable
internal fun SignaturePadDialog(
    outputDir: File,
    pageCount: Int,
    presets: List<SignaturePreset>,
    onSavePreset: (name: String, pngBytes: ByteArray, onResult: (Result<SignaturePreset>) -> Unit) -> Unit,
    onLoadPreset: (presetId: String, onLoaded: (ByteArray?) -> Unit) -> Unit,
    onDeletePreset: (presetId: String) -> Unit,
    onDismiss: () -> Unit,
    onSignatureSaved: (pngPath: String, applyToAllPages: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var inkColorArgb by remember { mutableStateOf(0xFF111111L) }
    var padWidth by remember { mutableFloatStateOf(720f) }
    var padHeight by remember { mutableFloatStateOf(360f) }

    // Imported / Preset image state (strictly max 1 image on the sign canvas)
    var canvasImage by remember { mutableStateOf<Bitmap?>(null) }
    var loadedImageName by remember { mutableStateOf<String?>(null) }
    var cropLeft by remember { mutableFloatStateOf(0f) }
    var cropTop by remember { mutableFloatStateOf(0f) }
    var cropRight by remember { mutableFloatStateOf(1f) }
    var cropBottom by remember { mutableFloatStateOf(1f) }
    var imgOffsetX by remember { mutableFloatStateOf(0f) } // normalized fraction of canvas width
    var imgOffsetY by remember { mutableFloatStateOf(0f) } // normalized fraction of canvas height
    var imgScale by remember { mutableFloatStateOf(0.88f) }
    var canvasMode by remember { mutableIntStateOf(0) } // 0 = Crop & Move, 1 = Draw (when image loaded)

    var presetsExpanded by remember { mutableStateOf(false) }
    var applyToAllPages by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var presetSaveError by remember { mutableStateOf<String?>(null) }

    fun resetImageConfig() {
        cropLeft = 0f
        cropTop = 0f
        cropRight = 1f
        cropBottom = 1f
        imgOffsetX = 0f
        imgOffsetY = 0f
        imgScale = 0.88f
    }

    fun decodeDownsampledBytes(bytes: ByteArray, maxDim: Int = 1200): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
        val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decOpts)
    }.getOrNull()

    fun computeImageDisplayRect(img: Bitmap, cw: Float, ch: Float): AndroidRectF {
        val baseScale = minOf(cw / img.width.coerceAtLeast(1).toFloat(), ch / img.height.coerceAtLeast(1).toFloat())
        val drawW = img.width * baseScale * imgScale
        val drawH = img.height * baseScale * imgScale
        val cx = cw / 2f + imgOffsetX * cw
        val cy = ch / 2f + imgOffsetY * ch
        return AndroidRectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
    }

    fun renderCompositeSignaturePngBytes(): ByteArray? {
        val img = canvasImage
        if (img == null && strokes.isEmpty()) return null
        val safeW = padWidth.coerceAtLeast(1f)
        val safeH = padHeight.coerceAtLeast(1f)
        val bmpW = 960
        val bmpH = (960f * (safeH / safeW)).roundToInt().coerceIn(320, 640)
        val outBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(outBmp)
        val sx = bmpW / safeW
        val sy = bmpH / safeH

        if (img != null) {
            val rect = computeImageDisplayRect(img, safeW, safeH)
            val srcLeft = (cropLeft * img.width).roundToInt().coerceIn(0, img.width - 1)
            val srcTop = (cropTop * img.height).roundToInt().coerceIn(0, img.height - 1)
            val srcRight = (cropRight * img.width).roundToInt().coerceIn(srcLeft + 1, img.width)
            val srcBottom = (cropBottom * img.height).roundToInt().coerceIn(srcTop + 1, img.height)
            val srcRect = AndroidRect(srcLeft, srcTop, srcRight, srcBottom)

            val dstLeft = (rect.left + cropLeft * rect.width()) * sx
            val dstTop = (rect.top + cropTop * rect.height()) * sy
            val dstRight = (rect.left + cropRight * rect.width()) * sx
            val dstBottom = (rect.top + cropBottom * rect.height()) * sy
            val dstRect = AndroidRectF(dstLeft, dstTop, dstRight, dstBottom)

            val bmpPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(img, srcRect, dstRect, bmpPaint)
        }

        if (strokes.isNotEmpty()) {
            val inkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = inkColorArgb.toInt()
                style = AndroidPaint.Style.STROKE
                strokeWidth = 10f
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
            }
            strokes.forEach { pts ->
                if (pts.size >= 2) {
                    val p = AndroidPath().apply {
                        moveTo(pts.first().x * sx, pts.first().y * sy)
                        for (i in 1 until pts.size) lineTo(pts[i].x * sx, pts[i].y * sy)
                    }
                    canvas.drawPath(p, inkPaint)
                }
            }
        }

        val bytes = ByteArrayOutputStream().use { baos ->
            outBmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }
        outBmp.recycle()
        return bytes
    }

    val importSigImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Signature_Image.png"

        val decoded = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()?.let { decodeDownsampledBytes(it) }

        if (decoded != null) {
            canvasImage = decoded
            loadedImageName = displayName
            resetImageConfig()
            canvasMode = 0 // Crop & Move immediately active
        } else {
            Toast.makeText(context, "Could not decode image", Toast.LENGTH_SHORT).show()
        }
    }

    val hasCanvasContent = canvasImage != null || strokes.isNotEmpty()
    val primaryColor = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Protect signature canvas window from screenshots/Recents thumbnails
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Sign PDF", style = MaterialTheme.typography.headlineSmall)
                    PrivacyTrustBadge(text = "AES-256 Encrypted")
                }

                // 1. VERY TOP: Use from Presets expandable menu (isolated encrypted signature presets)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { presetsExpanded = !presetsExpanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Use from Presets (${presets.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Icon(
                                imageVector = if (presetsExpanded) {
                                    Icons.Outlined.KeyboardArrowUp
                                } else {
                                    Icons.Outlined.KeyboardArrowDown
                                },
                                contentDescription = if (presetsExpanded) "Collapse presets" else "Expand presets",
                            )
                        }

                        AnimatedVisibility(visible = presetsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (presets.isEmpty()) {
                                    Text(
                                        text = "No saved presets yet. Draw or import a signature, then tap Save as Preset below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                    )
                                } else {
                                    presets.forEach { preset ->
                                        Surface(
                                            onClick = {
                                                onLoadPreset(preset.id) { bytes ->
                                                    val decoded = bytes?.let { decodeDownsampledBytes(it) }
                                                    if (decoded != null) {
                                                        // Clicking a preset strictly overrides current canvas content
                                                        strokes.clear()
                                                        currentStroke = emptyList()
                                                        canvasImage = decoded
                                                        loadedImageName = "${preset.name} (Preset)"
                                                        resetImageConfig()
                                                        canvasMode = 0
                                                        presetsExpanded = false
                                                    } else {
                                                        Toast.makeText(context, "Could not decrypt preset", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Draw,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Text(
                                                        text = preset.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                ExpressiveMorphingTonalIconButton(
                                                    onClick = { onDeletePreset(preset.id) },
                                                    modifier = Modifier.size(32.dp),
                                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                    ),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.DeleteOutline,
                                                        contentDescription = "Delete preset ${preset.name}",
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Add Signature Image above the canvas (strictly limited to 1 image)
                ExpressiveMorphingTonalButton(
                    onClick = { importSigImageLauncher.launch(arrayOf("image/*")) },
                    enabled = canvasImage == null,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (canvasImage == null) "Add Signature Image" else "1 Signature Image Loaded")
                }

                // Imported image file name + Reset & Delete actions directly below the option
                if (canvasImage != null && loadedImageName != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = loadedImageName.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            ExpressiveMorphingTonalButton(
                                onClick = { resetImageConfig() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier.height(34.dp),
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset", style = MaterialTheme.typography.labelMedium)
                            }
                            ExpressiveMorphingTonalIconButton(
                                onClick = {
                                    canvasImage = null
                                    loadedImageName = null
                                    resetImageConfig()
                                    canvasMode = 1
                                },
                                modifier = Modifier.size(34.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete signature image",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    // Mode switcher: Crop & Move vs Draw
                    ExpressiveConnectedButtonGroup(
                        options = listOf("Crop & Move", "Draw Ink"),
                        selectedIndex = canvasMode,
                        onSelect = { canvasMode = it },
                    )
                }

                // 3. Unified Sign Canvas: Interactive Crop Grid + Drag Move + Freehand Draw
                var dragTarget by remember { mutableIntStateOf(0) } // 1=TL,2=TR,3=BL,4=BR,5=T,6=B,7=L,8=R,9=MOVE
                val isCropMoveActive = canvasImage != null && canvasMode == 0

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .onSizeChanged { sz ->
                            padWidth = sz.width.toFloat().coerceAtLeast(1f)
                            padHeight = sz.height.toFloat().coerceAtLeast(1f)
                        }
                        .pointerInput(isCropMoveActive, canvasImage) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val img = canvasImage
                                    if (isCropMoveActive && img != null) {
                                        val rect = computeImageDisplayRect(img, w, h)
                                        val cl = rect.left + cropLeft * rect.width()
                                        val ct = rect.top + cropTop * rect.height()
                                        val cr = rect.left + cropRight * rect.width()
                                        val cb = rect.top + cropBottom * rect.height()
                                        val hit = 52f
                                        dragTarget = when {
                                            kotlin.math.hypot((offset.x - cl).toDouble(), (offset.y - ct).toDouble()) < hit -> 1
                                            kotlin.math.hypot((offset.x - cr).toDouble(), (offset.y - ct).toDouble()) < hit -> 2
                                            kotlin.math.hypot((offset.x - cl).toDouble(), (offset.y - cb).toDouble()) < hit -> 3
                                            kotlin.math.hypot((offset.x - cr).toDouble(), (offset.y - cb).toDouble()) < hit -> 4
                                            kotlin.math.abs(offset.y - ct) < hit && offset.x in cl..cr -> 5
                                            kotlin.math.abs(offset.y - cb) < hit && offset.x in cl..cr -> 6
                                            kotlin.math.abs(offset.x - cl) < hit && offset.y in ct..cb -> 7
                                            kotlin.math.abs(offset.x - cr) < hit && offset.y in ct..cb -> 8
                                            offset.x in cl..cr && offset.y in ct..cb -> 9
                                            else -> 9
                                        }
                                    } else {
                                        currentStroke = listOf(offset)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val img = canvasImage
                                    if (isCropMoveActive && img != null) {
                                        val rect = computeImageDisplayRect(img, w, h)
                                        val rw = rect.width().coerceAtLeast(1f)
                                        val rh = rect.height().coerceAtLeast(1f)
                                        val dxImg = dragAmount.x / rw
                                        val dyImg = dragAmount.y / rh
                                        val minGap = 0.14f
                                        when (dragTarget) {
                                            1 -> {
                                                cropLeft = (cropLeft + dxImg).coerceIn(0f, cropRight - minGap)
                                                cropTop = (cropTop + dyImg).coerceIn(0f, cropBottom - minGap)
                                            }
                                            2 -> {
                                                cropRight = (cropRight + dxImg).coerceIn(cropLeft + minGap, 1f)
                                                cropTop = (cropTop + dyImg).coerceIn(0f, cropBottom - minGap)
                                            }
                                            3 -> {
                                                cropLeft = (cropLeft + dxImg).coerceIn(0f, cropRight - minGap)
                                                cropBottom = (cropBottom + dyImg).coerceIn(cropTop + minGap, 1f)
                                            }
                                            4 -> {
                                                cropRight = (cropRight + dxImg).coerceIn(cropLeft + minGap, 1f)
                                                cropBottom = (cropBottom + dyImg).coerceIn(cropTop + minGap, 1f)
                                            }
                                            5 -> cropTop = (cropTop + dyImg).coerceIn(0f, cropBottom - minGap)
                                            6 -> cropBottom = (cropBottom + dyImg).coerceIn(cropTop + minGap, 1f)
                                            7 -> cropLeft = (cropLeft + dxImg).coerceIn(0f, cropRight - minGap)
                                            8 -> cropRight = (cropRight + dxImg).coerceIn(cropLeft + minGap, 1f)
                                            9 -> {
                                                imgOffsetX = (imgOffsetX + dragAmount.x / w).coerceIn(-0.45f, 0.45f)
                                                imgOffsetY = (imgOffsetY + dragAmount.y / h).coerceIn(-0.45f, 0.45f)
                                            }
                                        }
                                    } else {
                                        currentStroke = currentStroke + change.position
                                    }
                                },
                                onDragEnd = {
                                    if (isCropMoveActive) {
                                        dragTarget = 0
                                    } else {
                                        if (currentStroke.size >= 2) strokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    dragTarget = 0
                                    currentStroke = emptyList()
                                },
                            )
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val img = canvasImage
                        if (img != null) {
                            val imgBmp = img.asImageBitmap()
                            val rect = computeImageDisplayRect(img, size.width, size.height)
                            if (isCropMoveActive) {
                                // Show full image with gallery-style crop veil, rule-of-thirds grid & corner brackets
                                drawImage(
                                    image = imgBmp,
                                    dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
                                    dstSize = IntSize(
                                        rect.width().roundToInt().coerceAtLeast(1),
                                        rect.height().roundToInt().coerceAtLeast(1),
                                    ),
                                )
                                val cl = rect.left + cropLeft * rect.width()
                                val ct = rect.top + cropTop * rect.height()
                                val cr = rect.left + cropRight * rect.width()
                                val cb = rect.top + cropBottom * rect.height()
                                val cw = (cr - cl).coerceAtLeast(1f)
                                val ch = (cb - ct).coerceAtLeast(1f)

                                val veil = Color.Black.copy(alpha = 0.42f)
                                drawRect(veil, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, ct.coerceAtLeast(0f)))
                                drawRect(veil, Offset(0f, cb), androidx.compose.ui.geometry.Size(size.width, (size.height - cb).coerceAtLeast(0f)))
                                drawRect(veil, Offset(0f, ct), androidx.compose.ui.geometry.Size(cl.coerceAtLeast(0f), ch))
                                drawRect(veil, Offset(cr, ct), androidx.compose.ui.geometry.Size((size.width - cr).coerceAtLeast(0f), ch))

                                // Rule-of-thirds crop gridlines
                                val gridColor = primaryColor.copy(alpha = 0.55f)
                                for (k in 1..2) {
                                    val gx = cl + cw * (k / 3f)
                                    val gy = ct + ch * (k / 3f)
                                    drawLine(gridColor, Offset(gx, ct), Offset(gx, cb), strokeWidth = 1.5f)
                                    drawLine(gridColor, Offset(cl, gy), Offset(cr, gy), strokeWidth = 1.5f)
                                }

                                // Crop border & corner L-brackets
                                drawRect(primaryColor, Offset(cl, ct), androidx.compose.ui.geometry.Size(cw, ch), style = Stroke(3f))
                                val arm = 22f
                                val thick = 6.5f
                                drawLine(primaryColor, Offset(cl, ct), Offset(cl + arm, ct), strokeWidth = thick, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cl, ct), Offset(cl, ct + arm), strokeWidth = thick, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cr, ct), Offset(cr - arm, ct), strokeWidth = thick, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cr, ct), Offset(cr, ct + arm), strokeWidth = thick, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cl, cb), Offset(cl + arm, cb), strokeWidth = thick, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cl, cb), Offset(cl, cb - arm), strokeWidth = thick, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cr, cb), Offset(cr - arm, cb), strokeWidth = thick, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cr, cb), Offset(cr, cb - arm), strokeWidth = thick, cap = StrokeCap.Round)

                                // Edge midpoint drag bars
                                val midBar = 16f
                                drawLine(primaryColor, Offset(cl + cw / 2f - midBar / 2f, ct), Offset(cl + cw / 2f + midBar / 2f, ct), strokeWidth = 5.5f, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cl + cw / 2f - midBar / 2f, cb), Offset(cl + cw / 2f + midBar / 2f, cb), strokeWidth = 5.5f, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cl, ct + ch / 2f - midBar / 2f), Offset(cl, ct + ch / 2f + midBar / 2f), strokeWidth = 5.5f, cap = StrokeCap.Round)
                                drawLine(primaryColor, Offset(cr, ct + ch / 2f - midBar / 2f), Offset(cr, ct + ch / 2f + midBar / 2f), strokeWidth = 5.5f, cap = StrokeCap.Round)
                            } else {
                                // Draw mode: render only the cropped region cleanly in its positioned spot
                                val srcL = (cropLeft * img.width).roundToInt().coerceIn(0, img.width - 1)
                                val srcT = (cropTop * img.height).roundToInt().coerceIn(0, img.height - 1)
                                val srcR = (cropRight * img.width).roundToInt().coerceIn(srcL + 1, img.width)
                                val srcB = (cropBottom * img.height).roundToInt().coerceIn(srcT + 1, img.height)
                                val dstL = rect.left + cropLeft * rect.width()
                                val dstT = rect.top + cropTop * rect.height()
                                val dstW = (cropRight - cropLeft) * rect.width()
                                val dstH = (cropBottom - cropTop) * rect.height()
                                drawImage(
                                    image = imgBmp,
                                    srcOffset = IntOffset(srcL, srcT),
                                    srcSize = IntSize(srcR - srcL, srcB - srcT),
                                    dstOffset = IntOffset(dstL.roundToInt(), dstT.roundToInt()),
                                    dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1)),
                                )
                            }
                        }

                        // Drawn ink strokes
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

                    if (!hasCanvasContent) {
                        Text(
                            text = "Draw your signature here or add an image above",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }

                // Image Scale slider when Crop & Move is active
                if (isCropMoveActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Size", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = imgScale,
                            onValueChange = { imgScale = it },
                            valueRange = 0.35f..1.45f,
                            modifier = Modifier.weight(1f),
                        )
                        Text("${(imgScale * 100).roundToInt()}%", style = CleanScanMonoMetricStyle)
                    }
                    Text(
                        text = "Drag corners/edges to crop · Drag inside grid to move on canvas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 4. Ink Color Selection + Clear Ink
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
                    ExpressiveMorphingTonalButton(
                        onClick = { strokes.clear() },
                        enabled = strokes.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text("Clear Ink", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // 5. Below Canvas & Color Selection: Apply on all pages toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Apply on all pages",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (pageCount > 1) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                },
                            )
                            Text(
                                text = if (pageCount > 1) {
                                    "Places this signature across all $pageCount pages"
                                } else {
                                    "Current document has 1 page"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = applyToAllPages && pageCount > 1,
                            onCheckedChange = { applyToAllPages = it },
                            enabled = pageCount > 1,
                        )
                    }
                }

                // 6. Save Signature securely as a named Preset
                ExpressiveMorphingTonalButton(
                    onClick = {
                        presetNameInput = ""
                        presetSaveError = null
                        showSavePresetDialog = true
                    },
                    enabled = hasCanvasContent,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Signature as Preset")
                }

                // 7. Footer: Cancel + Place Signature (both filled M3E morphing buttons)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExpressiveMorphingTonalButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Cancel", maxLines = 1)
                    }
                    ExpressiveMorphingButton(
                        onClick = {
                            val bytes = renderCompositeSignaturePngBytes() ?: return@ExpressiveMorphingButton
                            outputDir.mkdirs()
                            val file = File(outputDir, "sig_${System.currentTimeMillis()}.png")
                            FileOutputStream(file).use { out -> out.write(bytes) }
                            onSignatureSaved(file.absolutePath, applyToAllPages && pageCount > 1)
                        },
                        enabled = hasCanvasContent,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Place Signature", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    // Save Preset Name Dialog — strictly rejects existing/duplicate names
    if (showSavePresetDialog) {
        val validation = remember(presetNameInput, presets) {
            SignaturePresetValidator.validateName(presetNameInput, presets)
        }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Save Signature Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Encrypted on this device with Android Keystore AES-256-GCM. Existing preset names cannot be reused.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = {
                            presetNameInput = it
                            presetSaveError = null
                        },
                        label = { Text("Preset name") },
                        placeholder = { Text("e.g. Official Signature") },
                        isError = presetSaveError != null || (presetNameInput.isNotEmpty() && validation is SignaturePresetNameValidation.Invalid),
                        supportingText = {
                            val msg = presetSaveError
                                ?: (validation as? SignaturePresetNameValidation.Invalid)?.reason?.takeIf { presetNameInput.isNotEmpty() }
                            if (msg != null) {
                                Text(msg)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = null,
            confirmButton = {
                ExpressiveDialogActionRow(
                    dismissText = "Cancel",
                    onDismiss = { showSavePresetDialog = false },
                    confirmText = "Save Preset",
                    onConfirm = {
                        val valid = validation as? SignaturePresetNameValidation.Valid ?: return@ExpressiveDialogActionRow
                        val bytes = renderCompositeSignaturePngBytes() ?: return@ExpressiveDialogActionRow
                        onSavePreset(valid.normalizedName, bytes) { result ->
                            result.onSuccess {
                                showSavePresetDialog = false
                                Toast.makeText(context, "Signature preset saved securely", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                presetSaveError = err.message ?: "Could not save preset"
                            }
                        }
                    },
                    confirmEnabled = validation is SignaturePresetNameValidation.Valid,
                )
            },
        )
    }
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
        dismissButton = null,
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveMorphingTonalButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                ExpressiveMorphingTonalButton(
                    onClick = {
                        val clean = fileName.trim().removeSuffix(".txt").ifBlank { "CleanScan_Text" }
                        onShareText("$clean.txt")
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                ExpressiveMorphingButton(
                    onClick = {
                        val clean = fileName.trim().removeSuffix(".txt").ifBlank { "CleanScan_Text" }
                        onSaveToDevice("$clean.txt")
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Save .txt", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            val sizeLabel = FileSizeFormatter.formatBytes(f.length())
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
                        Text("${result.format.label} · $sizeLabel", style = CleanScanMonoMetricStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
