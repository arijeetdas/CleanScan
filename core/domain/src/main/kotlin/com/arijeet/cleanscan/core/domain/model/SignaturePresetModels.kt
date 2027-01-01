package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.Serializable

/**
 * Metadata for an encrypted, device-local saved Signature Preset.
 * Strictly isolated from Biometric Vault PDF documents (separate directory, index, and Keystore key).
 */
@Serializable
data class SignaturePreset(
    val id: String,
    val name: String,
    val createdAtEpochMs: Long,
)

sealed interface SignaturePresetNameValidation {
    data class Valid(val normalizedName: String) : SignaturePresetNameValidation
    data class Invalid(val reason: String) : SignaturePresetNameValidation
}

/**
 * Pure-Kotlin validator ensuring preset names are clean and strictly unique (case-insensitive).
 */
object SignaturePresetValidator {
    const val MIN_NAME_LENGTH = 2
    const val MAX_NAME_LENGTH = 40

    fun validateName(
        rawName: String,
        existingPresets: List<SignaturePreset>,
    ): SignaturePresetNameValidation {
        val trimmed = rawName.trim().replace(Regex("""\s+"""), " ")
        if (trimmed.isEmpty()) {
            return SignaturePresetNameValidation.Invalid("Enter a name for this signature preset")
        }
        if (trimmed.length < MIN_NAME_LENGTH) {
            return SignaturePresetNameValidation.Invalid("Name must be at least $MIN_NAME_LENGTH characters")
        }
        if (trimmed.length > MAX_NAME_LENGTH) {
            return SignaturePresetNameValidation.Invalid("Name must be $MAX_NAME_LENGTH characters or fewer")
        }
        if (existingPresets.any { it.name.trim().equals(trimmed, ignoreCase = true) }) {
            return SignaturePresetNameValidation.Invalid("A preset named \"$trimmed\" already exists")
        }
        return SignaturePresetNameValidation.Valid(trimmed)
    }
}
