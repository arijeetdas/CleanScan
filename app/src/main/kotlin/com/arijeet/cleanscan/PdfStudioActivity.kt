package com.arijeet.cleanscan

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanAccentPalette
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanTheme
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanThemeMode
import com.arijeet.cleanscan.core.domain.model.AppAccentColor
import com.arijeet.cleanscan.core.domain.model.AppPreferences
import com.arijeet.cleanscan.core.domain.model.ThemePreference
import com.arijeet.cleanscan.core.domain.repository.PreferencesRepository
import com.arijeet.cleanscan.feature.onboarding.OnboardingRoute
import com.arijeet.cleanscan.feature.pdfstudio.PdfStudioRoute
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class PdfStudioActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    private var transientVaultPdfPath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isVaultReadOnly = intent?.getBooleanExtra(EXTRA_VAULT_READ_ONLY, false) ?: false
        val vaultTitle = intent?.getStringExtra(EXTRA_VAULT_TITLE)
        if (isVaultReadOnly) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        }

        val directLocalPath = intent?.getStringExtra(EXTRA_LOCAL_PDF_PATH)
        val externalUri = extractIncomingPdfUri(intent)
        val isDirectOpen = !directLocalPath.isNullOrBlank() || externalUri != null
        val localPdfPath = when {
            !directLocalPath.isNullOrBlank() && directLocalPath.startsWith("content://") ->
                copyUriToLocalCache(Uri.parse(directLocalPath))
            !directLocalPath.isNullOrBlank() -> directLocalPath
            externalUri != null -> copyUriToLocalCache(externalUri)
            else -> null
        }
        if (isVaultReadOnly) {
            transientVaultPdfPath = localPdfPath
        }

        setContent {
            val prefs by preferencesRepository
                .observePreferences()
                .collectAsStateWithLifecycle(initialValue = AppPreferences())

            val themeMode = when (prefs.themePreference) {
                ThemePreference.SYSTEM -> CleanScanThemeMode.SYSTEM
                ThemePreference.LIGHT -> CleanScanThemeMode.LIGHT
                ThemePreference.DARK -> CleanScanThemeMode.DARK
            }

            val isDark = when (themeMode) {
                CleanScanThemeMode.SYSTEM -> isSystemInDarkTheme()
                CleanScanThemeMode.LIGHT -> false
                CleanScanThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            val accentPalette = when (prefs.accentColor) {
                AppAccentColor.MINERAL_TEAL -> CleanScanAccentPalette.MINERAL_TEAL
                AppAccentColor.OCEAN_COBALT -> CleanScanAccentPalette.OCEAN_COBALT
                AppAccentColor.FOREST_EMERALD -> CleanScanAccentPalette.FOREST_EMERALD
                AppAccentColor.TERRACOTTA -> CleanScanAccentPalette.TERRACOTTA
                AppAccentColor.ROYAL_INDIGO -> CleanScanAccentPalette.ROYAL_INDIGO
                AppAccentColor.PLUM_BERRY -> CleanScanAccentPalette.PLUM_BERRY
                AppAccentColor.WARM_AMBER -> CleanScanAccentPalette.WARM_AMBER
                AppAccentColor.SLATE_GRAPHITE -> CleanScanAccentPalette.SLATE_GRAPHITE
            }

            CleanScanTheme(
                themeMode = themeMode,
                dynamicColor = prefs.dynamicColorEnabled,
                accentPalette = accentPalette,
                amoledBlack = prefs.amoledBlackEnabled,
            ) {
                val windowBgColor = MaterialTheme.colorScheme.background
                LaunchedEffect(isDark, prefs.amoledBlackEnabled, prefs.dynamicColorEnabled, prefs.accentColor) {
                    window.setBackgroundDrawable(ColorDrawable(windowBgColor.toArgb()))
                }
                if (!isDirectOpen && !prefs.onboardingCompleted) {
                    OnboardingRoute(
                        onFinished = { /* StateFlow switches cleanly to PdfStudioRoute */ },
                        onApplyPdfLauncherToggle = { pdfEnabled ->
                            LauncherAliasManager.applyPdfLauncherVisibility(this, pdfEnabled)
                        },
                    )
                } else {
                    PdfStudioRoute(
                        initialPdfPath = localPdfPath,
                        isVaultReadOnly = isVaultReadOnly,
                        vaultTitle = vaultTitle,
                    )
                }
            }
        }
    }

    private fun extractIncomingPdfUri(intent: Intent?): Uri? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> intent.data
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            else -> null
        }
    }

    private fun copyUriToLocalCache(uri: Uri): String? {
        val dir = File(cacheDir, "incoming_pdf").apply { mkdirs() }
        val displayName = resolveDisplayName(uri)
            ?.replace(Regex("""[^\w.\- ]"""), "_")
            ?.takeIf { it.isNotBlank() }
            ?: "Document_${SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())}.pdf"
        val finalName = if (displayName.endsWith(".pdf", ignoreCase = true)) displayName else "$displayName.pdf"
        val dest = File(dir, finalName)
        return runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
        }.getOrNull()
    }

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    override fun onDestroy() {
        val vaultTemp = transientVaultPdfPath
        if (vaultTemp != null) {
            runCatching {
                val f = File(vaultTemp)
                if (f.exists()) {
                    val len = f.length().coerceAtMost(8L * 1024L * 1024L).toInt()
                    if (len > 0) f.writeBytes(ByteArray(len))
                    f.delete()
                }
            }
            transientVaultPdfPath = null
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_LOCAL_PDF_PATH = "extra_local_pdf_path"
        const val EXTRA_VAULT_READ_ONLY = "extra_vault_read_only"
        const val EXTRA_VAULT_TITLE = "extra_vault_title"
    }
}
