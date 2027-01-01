package com.arijeet.cleanscan

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanAccentPalette
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanTheme
import com.arijeet.cleanscan.core.designsystem.theme.CleanScanThemeMode
import com.arijeet.cleanscan.core.domain.model.AppAccentColor
import com.arijeet.cleanscan.core.domain.model.AppPreferences
import com.arijeet.cleanscan.core.domain.model.ThemePreference
import com.arijeet.cleanscan.core.domain.repository.PreferencesRepository
import com.arijeet.cleanscan.feature.onboarding.OnboardingRoute
import com.arijeet.cleanscan.feature.pdfstudio.KycPdfRedactorRoute
import com.arijeet.cleanscan.feature.scanner.ScannerShellRoute
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class ScannerActivity : FragmentActivity() {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    private val pendingScannedPaths = mutableStateOf<List<String>>(emptyList())
    private var quickScanRequested = mutableStateOf(false)

    private val documentScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pages = scanResult?.pages.orEmpty()
            if (pages.isNotEmpty()) {
                val scansDir = File(filesDir, "documents").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
                val savedPaths = mutableListOf<String>()
                pages.forEachIndexed { idx, page ->
                    val suffix = if (pages.size > 1) "_p${idx + 1}" else ""
                    val dest = File(scansDir, "CleanScan_${stamp}${suffix}.jpg")
                    runCatching {
                        contentResolver.openInputStream(page.imageUri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (dest.exists() && dest.length() > 0L) {
                            savedPaths += dest.absolutePath
                        }
                    }
                }
                if (savedPaths.isNotEmpty()) {
                    pendingScannedPaths.value = savedPaths
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.action == ACTION_QUICK_SCAN) {
            quickScanRequested.value = true
        }

        setContent {
            val prefsState by preferencesRepository
                .observePreferences()
                .collectAsStateWithLifecycle(initialValue = null)

            val prefs = prefsState ?: AppPreferences()
            val prefsLoaded = prefsState != null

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

            // Enforce full onboarding completion BEFORE launching the Quick Scan shortcut flow
            LaunchedEffect(quickScanRequested.value, prefsLoaded, prefs.onboardingCompleted) {
                if (quickScanRequested.value && prefsLoaded && prefs.onboardingCompleted) {
                    quickScanRequested.value = false
                    launchMlKitDocumentScanner()
                }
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
                if (!prefsLoaded) return@CleanScanTheme
                AnimatedContent(
                    targetState = prefs.onboardingCompleted,
                    transitionSpec = {
                        (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 3 } +
                            fadeIn(tween(360)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(420))) togetherWith
                            (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 4 } +
                                fadeOut(tween(240)))
                    },
                    label = "onboarding_to_home_transition",
                ) { completed ->
                    if (!completed) {
                        OnboardingRoute(
                            onFinished = { /* StateFlow switches cleanly to Home */ },
                            onApplyPdfLauncherToggle = { pdfEnabled ->
                                LauncherAliasManager.applyPdfLauncherVisibility(this@ScannerActivity, pdfEnabled)
                            },
                        )
                    } else {
                        ScannerShellRoute(
                            pendingScannedPaths = pendingScannedPaths.value,
                            onConsumedScannedPaths = { pendingScannedPaths.value = emptyList() },
                            onRequestDocumentScan = { launchMlKitDocumentScanner() },
                            onOpenPdfInStudio = { pdfPath ->
                                val intent = Intent(this@ScannerActivity, PdfStudioActivity::class.java).apply {
                                    putExtra(PdfStudioActivity.EXTRA_LOCAL_PDF_PATH, pdfPath)
                                }
                                startActivity(intent)
                            },
                            onOpenVaultPdfReadOnly = { tempPdfPath, title ->
                                val intent = Intent(this@ScannerActivity, PdfStudioActivity::class.java).apply {
                                    putExtra(PdfStudioActivity.EXTRA_LOCAL_PDF_PATH, tempPdfPath)
                                    putExtra(PdfStudioActivity.EXTRA_VAULT_READ_ONLY, true)
                                    putExtra(PdfStudioActivity.EXTRA_VAULT_TITLE, title)
                                }
                                startActivity(intent)
                            },
                            onApplyPdfLauncherAlias = { pdfOn ->
                                LauncherAliasManager.applyPdfLauncherVisibility(this@ScannerActivity, pdfOn)
                            },
                            onRequestBiometricUnlock = { onUnlocked ->
                                promptBiometricUnlock(onUnlocked)
                            },
                            kycRedactContent = { KycPdfRedactorRoute() },
                        )
                    }
                }
            }
        }
    }

    private fun launchMlKitDocumentScanner() {
        runCatching {
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .build()

            val scanner = GmsDocumentScanning.getClient(options)
            scanner.getStartScanIntent(this)
                .addOnSuccessListener { intentSender ->
                    documentScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                }
                .addOnFailureListener {
                    Toast.makeText(
                        this,
                        "Document Scanner unavailable on this device; use Photo Picker import.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
        }.onFailure {
            Toast.makeText(
                this,
                "Document Scanner unavailable; use Photo Picker import instead.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun promptBiometricUnlock(onUnlocked: () -> Unit) {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onUnlocked()
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Secure Vault")
            .setSubtitle("Authenticate with biometric or device password to access your private PDFs")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_QUICK_SCAN) {
            quickScanRequested.value = true
        }
    }

    companion object {
        const val ACTION_QUICK_SCAN = "com.arijeet.cleanscan.ACTION_QUICK_SCAN"
    }
}
