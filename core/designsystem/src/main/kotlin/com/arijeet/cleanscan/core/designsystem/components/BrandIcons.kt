package com.arijeet.cleanscan.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Native Compose vector drawing of the CleanScan app icon
 * (Deep Mineral Teal rounded square, 4 pale-mint corner scan brackets, white privacy shield with 2 teal pill bars).
 */
@Composable
fun CleanScanAppIcon(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)
        val teal = Color(0xFF006A60)
        val mint = Color(0xFFC6EFE6)

        // Rounded square background
        drawRoundRect(
            color = teal,
            size = Size(s, s),
            cornerRadius = CornerRadius(s * 0.24f, s * 0.24f),
        )

        // Four rounded corner scan brackets
        val stroke = Stroke(width = s * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val inset = s * 0.19f
        val arm = s * 0.16f
        val r = s * 0.08f

        fun drawCorner(path: Path) = drawPath(path = path, color = mint, style = stroke)

        // Top-Left
        drawCorner(
            Path().apply {
                moveTo(inset, inset + arm)
                lineTo(inset, inset + r)
                arcTo(Rect(inset, inset, inset + r * 2, inset + r * 2), 180f, 90f, false)
                lineTo(inset + arm, inset)
            },
        )
        // Top-Right
        drawCorner(
            Path().apply {
                moveTo(s - inset - arm, inset)
                lineTo(s - inset - r, inset)
                arcTo(Rect(s - inset - r * 2, inset, s - inset, inset + r * 2), 270f, 90f, false)
                lineTo(s - inset, inset + arm)
            },
        )
        // Bottom-Left
        drawCorner(
            Path().apply {
                moveTo(inset, s - inset - arm)
                lineTo(inset, s - inset - r)
                arcTo(Rect(inset, s - inset - r * 2, inset + r * 2, s - inset), 180f, -90f, false)
                lineTo(inset + arm, s - inset)
            },
        )
        // Bottom-Right
        drawCorner(
            Path().apply {
                moveTo(s - inset - arm, s - inset)
                lineTo(s - inset - r, s - inset)
                arcTo(Rect(s - inset - r * 2, s - inset - r * 2, s - inset, s - inset), 90f, -90f, false)
                lineTo(s - inset, s - inset - arm)
            },
        )

        // Centered rounded-top privacy shield
        val shield = Path().apply {
            val l = s * 0.31f
            val rr = s * 0.69f
            val t = s * 0.28f
            val midY = s * 0.53f
            val botY = s * 0.74f
            val cr = s * 0.055f
            moveTo(l + cr, t)
            lineTo(rr - cr, t)
            quadraticTo(rr, t, rr, t + cr)
            lineTo(rr, midY)
            cubicTo(rr, s * 0.65f, s * 0.60f, s * 0.71f, s * 0.50f, botY)
            cubicTo(s * 0.40f, s * 0.71f, l, s * 0.65f, l, midY)
            lineTo(l, t + cr)
            quadraticTo(l, t, l + cr, t)
            close()
        }
        drawPath(path = shield, color = Color.White)

        // Two horizontal teal pill cutouts
        val barH = s * 0.048f
        drawRoundRect(
            color = teal,
            topLeft = Offset(s * 0.42f, s * 0.415f),
            size = Size(s * 0.16f, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
        )
        drawRoundRect(
            color = teal,
            topLeft = Offset(s * 0.37f, s * 0.505f),
            size = Size(s * 0.26f, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
        )
    }
}

/**
 * Native Compose vector drawing of the CleanScan PDF app icon
 * (Warm Terracotta rounded square, peach back document, white front document with dog-ear fold & 2 pill bars).
 */
@Composable
fun CleanScanPdfAppIcon(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val s = minOf(this.size.width, this.size.height)
        val terracotta = Color(0xFFE0633C)
        val peach = Color(0xFFFBD2C0)

        // Rounded square background
        drawRoundRect(
            color = terracotta,
            size = Size(s, s),
            cornerRadius = CornerRadius(s * 0.24f, s * 0.24f),
        )

        // Back sheet
        drawRoundRect(
            color = peach,
            topLeft = Offset(s * 0.32f, s * 0.20f),
            size = Size(s * 0.43f, s * 0.54f),
            cornerRadius = CornerRadius(s * 0.06f, s * 0.06f),
        )

        // Front sheet with folded top-right dog-ear
        val l = s * 0.25f
        val t = s * 0.26f
        val r = s * 0.68f
        val b = s * 0.80f
        val fold = s * 0.13f
        val cr = s * 0.055f

        val front = Path().apply {
            moveTo(l + cr, t)
            lineTo(r - fold, t)
            lineTo(r, t + fold)
            lineTo(r, b - cr)
            quadraticTo(r, b, r - cr, b)
            lineTo(l + cr, b)
            quadraticTo(l, b, l, b - cr)
            lineTo(l, t + cr)
            quadraticTo(l, t, l + cr, t)
            close()
        }
        drawPath(path = front, color = Color.White)

        // Dog-ear fold flap
        val dogEar = Path().apply {
            moveTo(r - fold, t)
            lineTo(r - fold, t + fold - cr * 0.5f)
            quadraticTo(r - fold, t + fold, r - fold + cr * 0.5f, t + fold)
            lineTo(r, t + fold)
            close()
        }
        drawPath(path = dogEar, color = peach)

        // Two terracotta pill bars
        val barH = s * 0.046f
        drawRoundRect(
            color = terracotta,
            topLeft = Offset(s * 0.39f, s * 0.465f),
            size = Size(s * 0.16f, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
        )
        drawRoundRect(
            color = terracotta,
            topLeft = Offset(s * 0.33f, s * 0.555f),
            size = Size(s * 0.28f, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
        )
    }
}

@Composable
fun CleanScanHeaderTitle(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CleanScanAppIcon(size = 30.dp)
        Text(
            text = "CleanScan",
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
fun CleanScanPdfHeaderTitle(
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CleanScanPdfAppIcon(size = 30.dp)
        androidx.compose.foundation.layout.Column {
            Text(
                text = "CleanScan PDF",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
