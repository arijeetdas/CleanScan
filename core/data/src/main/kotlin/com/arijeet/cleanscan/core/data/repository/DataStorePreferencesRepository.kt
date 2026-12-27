package com.arijeet.cleanscan.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.arijeet.cleanscan.core.domain.model.AppAccentColor
import com.arijeet.cleanscan.core.domain.model.AppPreferences
import com.arijeet.cleanscan.core.domain.model.ThemePreference
import com.arijeet.cleanscan.core.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStorePreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

    override fun observePreferences(): Flow<AppPreferences> =
        dataStore.data.map { prefs ->
            AppPreferences(
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                onboardingVersion = prefs[KEY_ONBOARDING_VERSION] ?: 1,
                themePreference = prefs[KEY_THEME_PREF]
                    ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                    ?: ThemePreference.SYSTEM,
                dynamicColorEnabled = prefs[KEY_DYNAMIC_COLOR] ?: true,
                accentColor = prefs[KEY_ACCENT_COLOR]
                    ?.let { runCatching { AppAccentColor.valueOf(it) }.getOrNull() }
                    ?: AppAccentColor.MINERAL_TEAL,
                amoledBlackEnabled = prefs[KEY_AMOLED_BLACK] ?: false,
                biometricVaultEnabled = prefs[KEY_BIOMETRIC_VAULT] ?: false,
                scannerLauncherEnabled = true,
                pdfLauncherEnabled = prefs[KEY_PDF_LAUNCHER] ?: false,
            )
        }

    override suspend fun setOnboardingCompleted(completed: Boolean, version: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
            prefs[KEY_ONBOARDING_VERSION] = version
        }
    }

    override suspend fun setThemePreference(theme: ThemePreference) {
        dataStore.edit { it[KEY_THEME_PREF] = theme.name }
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setAccentColor(color: AppAccentColor) {
        dataStore.edit { it[KEY_ACCENT_COLOR] = color.name }
    }

    override suspend fun setAmoledBlackEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_AMOLED_BLACK] = enabled }
    }

    override suspend fun setBiometricVaultEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_BIOMETRIC_VAULT] = enabled }
    }

    override suspend fun setLauncherVisibility(scannerEnabled: Boolean, pdfEnabled: Boolean) {
        // Safety guard: never allow both launcher icons to be disabled simultaneously.
        val safeScanner = if (!scannerEnabled && !pdfEnabled) true else scannerEnabled
        dataStore.edit { prefs ->
            prefs[KEY_SCANNER_LAUNCHER] = safeScanner
            prefs[KEY_PDF_LAUNCHER] = pdfEnabled
        }
    }

    private companion object {
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_ONBOARDING_VERSION = intPreferencesKey("onboarding_version")
        val KEY_THEME_PREF = stringPreferencesKey("theme_preference")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        val KEY_AMOLED_BLACK = booleanPreferencesKey("amoled_black_enabled")
        val KEY_BIOMETRIC_VAULT = booleanPreferencesKey("biometric_vault_enabled")
        val KEY_SCANNER_LAUNCHER = booleanPreferencesKey("scanner_launcher_enabled")
        val KEY_PDF_LAUNCHER = booleanPreferencesKey("pdf_launcher_enabled")
    }
}
