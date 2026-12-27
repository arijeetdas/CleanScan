package com.arijeet.cleanscan

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Toggles the optional .LauncherPdfStudio ("CleanScan PDF") shortcut.
 * Primary CleanScan launcher icon (.LauncherScanner) always stays enabled.
 */
object LauncherAliasManager {

    private const val ALIAS_PDF = "com.arijeet.cleanscan.LauncherPdfStudio"

    fun applyPdfLauncherVisibility(context: Context, pdfEnabled: Boolean) {
        val desired = if (pdfEnabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, ALIAS_PDF),
            desired,
            PackageManager.DONT_KILL_APP,
        )
    }
}
