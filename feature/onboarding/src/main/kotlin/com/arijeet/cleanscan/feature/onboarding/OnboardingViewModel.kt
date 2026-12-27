package com.arijeet.cleanscan.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arijeet.cleanscan.core.domain.model.AppPreferences
import com.arijeet.cleanscan.core.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository
        .observePreferences()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences(),
        )

    fun setBiometricVaultEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricVaultEnabled(enabled)
        }
    }

    fun setPdfLauncherEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = preferences.value
            preferencesRepository.setLauncherVisibility(
                scannerEnabled = current.scannerLauncherEnabled,
                pdfEnabled = enabled,
            )
        }
    }

    fun completeOnboarding(onCompleted: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(completed = true, version = 1)
            onCompleted()
        }
    }
}
