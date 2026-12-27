package com.arijeet.cleanscan.core.designsystem.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class CleanScanWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

@Composable
fun rememberCleanScanWidthClass(): CleanScanWidthClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp >= 840 -> CleanScanWidthClass.EXPANDED
        widthDp >= 600 -> CleanScanWidthClass.MEDIUM
        else -> CleanScanWidthClass.COMPACT
    }
}

fun CleanScanWidthClass.horizontalPageMargin(): Dp = when (this) {
    CleanScanWidthClass.COMPACT -> 16.dp
    CleanScanWidthClass.MEDIUM -> 24.dp
    CleanScanWidthClass.EXPANDED -> 24.dp
}
