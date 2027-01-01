package com.arijeet.cleanscan.core.designsystem.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

enum class CleanScanThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class CleanScanAccentPalette(
    val label: String,
    val swatchColor: Color,
    val lightPrimary: Color,
    val lightContainer: Color,
    val onLightContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val onDarkContainer: Color,
) {
    MINERAL_TEAL(
        label = "Mineral Teal",
        swatchColor = Color(0xFF006A60),
        lightPrimary = Color(0xFF005048),
        lightContainer = Color(0xFF006A60),
        onLightContainer = Color(0xFF95E7DA),
        darkPrimary = Color(0xFF84D5C8),
        darkOnPrimary = Color(0xFF003732),
        darkContainer = Color(0xFF006A60),
        onDarkContainer = Color(0xFF95E7DA),
    ),
    OCEAN_COBALT(
        label = "Ocean Cobalt",
        swatchColor = Color(0xFF1565C0),
        lightPrimary = Color(0xFF1565C0),
        lightContainer = Color(0xFFD6E3FF),
        onLightContainer = Color(0xFF001B3E),
        darkPrimary = Color(0xFFA9C7FF),
        darkOnPrimary = Color(0xFF003063),
        darkContainer = Color(0xFF00468C),
        onDarkContainer = Color(0xFFD6E3FF),
    ),
    FOREST_EMERALD(
        label = "Forest Emerald",
        swatchColor = Color(0xFF1B6D42),
        lightPrimary = Color(0xFF1B6D42),
        lightContainer = Color(0xFFA5F5BF),
        onLightContainer = Color(0xFF002110),
        darkPrimary = Color(0xFF89D8A4),
        darkOnPrimary = Color(0xFF00391D),
        darkContainer = Color(0xFF00522D),
        onDarkContainer = Color(0xFFA5F5BF),
    ),
    TERRACOTTA(
        label = "Terracotta",
        swatchColor = Color(0xFFB84426),
        lightPrimary = Color(0xFFA93B1F),
        lightContainer = Color(0xFFFFDBD1),
        onLightContainer = Color(0xFF3B0900),
        darkPrimary = Color(0xFFFFB5A0),
        darkOnPrimary = Color(0xFF5F1502),
        darkContainer = Color(0xFF86240A),
        onDarkContainer = Color(0xFFFFDBD1),
    ),
    ROYAL_INDIGO(
        label = "Royal Indigo",
        swatchColor = Color(0xFF4F46E5),
        lightPrimary = Color(0xFF4338CA),
        lightContainer = Color(0xFFE0E0FF),
        onLightContainer = Color(0xFF0D006A),
        darkPrimary = Color(0xFFBFC2FF),
        darkOnPrimary = Color(0xFF1E138A),
        darkContainer = Color(0xFF3328A8),
        onDarkContainer = Color(0xFFE0E0FF),
    ),
    PLUM_BERRY(
        label = "Plum Berry",
        swatchColor = Color(0xFF8E24AA),
        lightPrimary = Color(0xFF83229D),
        lightContainer = Color(0xFFFCD7FF),
        onLightContainer = Color(0xFF320042),
        darkPrimary = Color(0xFFF3B0FF),
        darkOnPrimary = Color(0xFF510068),
        darkContainer = Color(0xFF6B0A84),
        onDarkContainer = Color(0xFFFCD7FF),
    ),
    WARM_AMBER(
        label = "Warm Amber",
        swatchColor = Color(0xFF8C5000),
        lightPrimary = Color(0xFF854D00),
        lightContainer = Color(0xFFFFDCBC),
        onLightContainer = Color(0xFF2B1600),
        darkPrimary = Color(0xFFFFB870),
        darkOnPrimary = Color(0xFF472800),
        darkContainer = Color(0xFF653B00),
        onDarkContainer = Color(0xFFFFDCBC),
    ),
    SLATE_GRAPHITE(
        label = "Slate Graphite",
        swatchColor = Color(0xFF455A64),
        lightPrimary = Color(0xFF3B505A),
        lightContainer = Color(0xFFCDE6F3),
        onLightContainer = Color(0xFF061E27),
        darkPrimary = Color(0xFFB1CBD7),
        darkOnPrimary = Color(0xFF1B343E),
        darkContainer = Color(0xFF324B56),
        onDarkContainer = Color(0xFFCDE6F3),
    ),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CleanScanTheme(
    themeMode: CleanScanThemeMode = CleanScanThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    accentPalette: CleanScanAccentPalette = CleanScanAccentPalette.MINERAL_TEAL,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        CleanScanThemeMode.SYSTEM -> isSystemInDarkTheme()
        CleanScanThemeMode.LIGHT -> false
        CleanScanThemeMode.DARK -> true
    }

    val context = LocalContext.current

    fun applyTonalSurfaceTint(scheme: ColorScheme, seed: Color): ColorScheme {
        val bgTint = if (darkTheme) 0.085f else 0.05f
        val cardTint = if (darkTheme) 0.12f else 0.075f
        val highTint = if (darkTheme) 0.16f else 0.105f
        return scheme.copy(
            background = lerp(scheme.background, seed, bgTint),
            surface = lerp(scheme.surface, seed, bgTint),
            surfaceDim = lerp(scheme.surfaceDim, seed, bgTint),
            surfaceContainerLowest = lerp(scheme.surfaceContainerLowest, seed, bgTint * 0.7f),
            surfaceContainerLow = lerp(scheme.surfaceContainerLow, seed, cardTint),
            surfaceContainer = lerp(scheme.surfaceContainer, seed, cardTint),
            surfaceContainerHigh = lerp(scheme.surfaceContainerHigh, seed, highTint),
            surfaceContainerHighest = lerp(scheme.surfaceContainerHighest, seed, highTint),
        )
    }

    val baseColorScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val raw = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            applyTonalSurfaceTint(raw, raw.primary)
        }
        accentPalette == CleanScanAccentPalette.MINERAL_TEAL -> {
            val raw = if (darkTheme) CleanScanDarkColorScheme else CleanScanLightColorScheme
            applyTonalSurfaceTint(raw, accentPalette.swatchColor)
        }
        darkTheme -> {
            val accented = CleanScanDarkColorScheme.copy(
                primary = accentPalette.darkPrimary,
                onPrimary = accentPalette.darkOnPrimary,
                primaryContainer = accentPalette.darkContainer,
                onPrimaryContainer = accentPalette.onDarkContainer,
                secondaryContainer = accentPalette.darkContainer.copy(alpha = 0.72f),
                onSecondaryContainer = accentPalette.onDarkContainer,
                inversePrimary = accentPalette.lightPrimary,
            )
            applyTonalSurfaceTint(accented, accentPalette.darkPrimary)
        }
        else -> {
            val accented = CleanScanLightColorScheme.copy(
                primary = accentPalette.lightPrimary,
                onPrimary = Color.White,
                primaryContainer = accentPalette.lightContainer,
                onPrimaryContainer = accentPalette.onLightContainer,
                secondaryContainer = accentPalette.lightContainer,
                onSecondaryContainer = accentPalette.onLightContainer,
                inversePrimary = accentPalette.darkPrimary,
            )
            applyTonalSurfaceTint(accented, accentPalette.lightPrimary)
        }
    }

    // AMOLED True Black ONLY overrides the main background/surface to pitch black,
    // leaving Monet-tinted containers, cards, buttons & accents intact.
    val colorScheme = if (darkTheme && amoledBlack) {
        baseColorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceDim = Color.Black,
        )
    } else {
        baseColorScheme
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val reducedMotion = rememberReducedMotion()
    val animatedColorScheme = if (reducedMotion) {
        colorScheme
    } else {
        animateColorScheme(colorScheme)
    }

    CompositionLocalProvider(
        LocalCleanScanColors provides extendedColors,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialExpressiveTheme(
            colorScheme = animatedColorScheme,
            motionScheme = if (reducedMotion) MotionScheme.standard() else MotionScheme.expressive(),
            shapes = CleanScanShapes,
            typography = CleanScanTypography,
            content = content,
        )
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 320, easing = FastOutSlowInEasing)

    @Composable
    fun Color.anim(label: String): Color = animateColorAsState(this, spec, label = label).value

    return target.copy(
        primary = target.primary.anim("primary"),
        onPrimary = target.onPrimary.anim("onPrimary"),
        primaryContainer = target.primaryContainer.anim("primaryContainer"),
        onPrimaryContainer = target.onPrimaryContainer.anim("onPrimaryContainer"),
        secondary = target.secondary.anim("secondary"),
        onSecondary = target.onSecondary.anim("onSecondary"),
        secondaryContainer = target.secondaryContainer.anim("secondaryContainer"),
        onSecondaryContainer = target.onSecondaryContainer.anim("onSecondaryContainer"),
        tertiary = target.tertiary.anim("tertiary"),
        onTertiary = target.onTertiary.anim("onTertiary"),
        tertiaryContainer = target.tertiaryContainer.anim("tertiaryContainer"),
        onTertiaryContainer = target.onTertiaryContainer.anim("onTertiaryContainer"),
        background = target.background.anim("background"),
        onBackground = target.onBackground.anim("onBackground"),
        surface = target.surface.anim("surface"),
        onSurface = target.onSurface.anim("onSurface"),
        surfaceVariant = target.surfaceVariant.anim("surfaceVariant"),
        onSurfaceVariant = target.onSurfaceVariant.anim("onSurfaceVariant"),
        surfaceDim = target.surfaceDim.anim("surfaceDim"),
        surfaceBright = target.surfaceBright.anim("surfaceBright"),
        surfaceContainerLowest = target.surfaceContainerLowest.anim("surfaceContainerLowest"),
        surfaceContainerLow = target.surfaceContainerLow.anim("surfaceContainerLow"),
        surfaceContainer = target.surfaceContainer.anim("surfaceContainer"),
        surfaceContainerHigh = target.surfaceContainerHigh.anim("surfaceContainerHigh"),
        surfaceContainerHighest = target.surfaceContainerHighest.anim("surfaceContainerHighest"),
        outline = target.outline.anim("outline"),
        outlineVariant = target.outlineVariant.anim("outlineVariant"),
        inverseSurface = target.inverseSurface.anim("inverseSurface"),
        inverseOnSurface = target.inverseOnSurface.anim("inverseOnSurface"),
        inversePrimary = target.inversePrimary.anim("inversePrimary"),
    )
}
