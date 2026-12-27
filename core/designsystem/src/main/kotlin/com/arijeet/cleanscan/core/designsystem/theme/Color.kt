package com.arijeet.cleanscan.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// --- Fallback Seed Palette (Deep Mineral Teal #006A60) from Stitch Design System ---

val CleanScanLightColorScheme = lightColorScheme(
    primary = Color(0xFF005048),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF006A60),
    onPrimaryContainer = Color(0xFF95E7DA),
    secondary = Color(0xFF4A635F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCAE5E0),
    onSecondaryContainer = Color(0xFF4E6763),
    tertiary = Color(0xFF693B00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF8B4F00),
    onTertiaryContainer = Color(0xFFFFCEA3),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF7FAF8),
    onBackground = Color(0xFF181C1B),
    surface = Color(0xFFF7FAF8),
    onSurface = Color(0xFF181C1B),
    surfaceVariant = Color(0xFFDAE5E2),
    onSurfaceVariant = Color(0xFF3E4947),
    surfaceDim = Color(0xFFD7DBD9),
    surfaceBright = Color(0xFFF7FAF8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4F2),
    surfaceContainer = Color(0xFFEBEFEC),
    surfaceContainerHigh = Color(0xFFE5E9E7),
    surfaceContainerHighest = Color(0xFFE0E3E1),
    outline = Color(0xFF6E7977),
    outlineVariant = Color(0xFFBEC9C6),
    inverseSurface = Color(0xFF2D3130),
    inverseOnSurface = Color(0xFFEEF1EF),
    inversePrimary = Color(0xFF84D5C8),
)

val CleanScanDarkColorScheme = darkColorScheme(
    primary = Color(0xFF84D5C8),
    onPrimary = Color(0xFF003732),
    primaryContainer = Color(0xFF006A60),
    onPrimaryContainer = Color(0xFF95E7DA),
    secondary = Color(0xFFB1CCC7),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF354E4A),
    onSecondaryContainer = Color(0xFFA3BEB9),
    tertiary = Color(0xFFFFB873),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF8B4F00),
    onTertiaryContainer = Color(0xFFFFCEA3),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101413),
    onBackground = Color(0xFFE0E3E1),
    surface = Color(0xFF101413),
    onSurface = Color(0xFFE0E3E1),
    surfaceVariant = Color(0xFF3E4947),
    onSurfaceVariant = Color(0xFFBEC9C6),
    surfaceDim = Color(0xFF101413),
    surfaceBright = Color(0xFF363A39),
    surfaceContainerLowest = Color(0xFF0B0F0E),
    surfaceContainerLow = Color(0xFF181C1B),
    surfaceContainer = Color(0xFF1C201F),
    surfaceContainerHigh = Color(0xFF272B2A),
    surfaceContainerHighest = Color(0xFF313634),
    outline = Color(0xFF889390),
    outlineVariant = Color(0xFF3E4947),
    inverseSurface = Color(0xFFE0E3E1),
    inverseOnSurface = Color(0xFF2D3130),
    inversePrimary = Color(0xFF016A60),
)

/**
 * Locked semantic colors independent of Monet wallpaper tinting.
 * Canvas mask colors (redactBlack, redactWhite) are strictly pure for irreversible redaction.
 */
@Immutable
data class CleanScanExtendedColors(
    val verifiedPrivacy: Color,
    val onVerifiedPrivacy: Color,
    val verifiedPrivacyContainer: Color,
    val onVerifiedPrivacyContainer: Color,
    val caution: Color,
    val onCaution: Color,
    val cautionContainer: Color,
    val onCautionContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val pdfAccent: Color,
    val onPdfAccent: Color,
    val redactBlack: Color = Color(0xFF000000),
    val redactWhite: Color = Color(0xFFFFFFFF),
)

val LightExtendedColors = CleanScanExtendedColors(
    verifiedPrivacy = Color(0xFF1B8755),
    onVerifiedPrivacy = Color(0xFFFFFFFF),
    verifiedPrivacyContainer = Color(0xFFD1F2E1),
    onVerifiedPrivacyContainer = Color(0xFF0B3D26),
    caution = Color(0xFFB45309),
    onCaution = Color(0xFFFFFFFF),
    cautionContainer = Color(0xFFFEF3C7),
    onCautionContainer = Color(0xFF5C2800),
    danger = Color(0xFFBA1A1A),
    onDanger = Color(0xFFFFFFFF),
    dangerContainer = Color(0xFFFFDAD6),
    onDangerContainer = Color(0xFF93000A),
    pdfAccent = Color(0xFFC85A3F),
    onPdfAccent = Color(0xFFFFFFFF),
)

val DarkExtendedColors = CleanScanExtendedColors(
    verifiedPrivacy = Color(0xFF4ADE99),
    onVerifiedPrivacy = Color(0xFF00381F),
    verifiedPrivacyContainer = Color(0xFF0B3D26),
    onVerifiedPrivacyContainer = Color(0xFFD1F2E1),
    caution = Color(0xFFFBBF24),
    onCaution = Color(0xFF4A2500),
    cautionContainer = Color(0xFF4A2500),
    onCautionContainer = Color(0xFFFEF3C7),
    danger = Color(0xFFFFB4AB),
    onDanger = Color(0xFF690005),
    dangerContainer = Color(0xFF93000A),
    onDangerContainer = Color(0xFFFFDAD6),
    pdfAccent = Color(0xFFE8836B),
    onPdfAccent = Color(0xFF101010),
)

val LocalCleanScanColors = staticCompositionLocalOf { LightExtendedColors }
