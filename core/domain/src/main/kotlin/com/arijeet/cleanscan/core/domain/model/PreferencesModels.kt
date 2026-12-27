package com.arijeet.cleanscan.core.domain.model

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppAccentColor {
    MINERAL_TEAL,
    OCEAN_COBALT,
    FOREST_EMERALD,
    TERRACOTTA,
    ROYAL_INDIGO,
    PLUM_BERRY,
    WARM_AMBER,
    SLATE_GRAPHITE,
}

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val onboardingVersion: Int = 1,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val accentColor: AppAccentColor = AppAccentColor.MINERAL_TEAL,
    val amoledBlackEnabled: Boolean = false,
    val biometricVaultEnabled: Boolean = false,
    val scannerLauncherEnabled: Boolean = true,
    val pdfLauncherEnabled: Boolean = false,
)
