package com.arijeet.cleanscan.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignaturePresetValidatorTest {

    private val existing = listOf(
        SignaturePreset(id = "1", name = "Official Sign", createdAtEpochMs = 1_000L),
        SignaturePreset(id = "2", name = "Initials", createdAtEpochMs = 2_000L),
    )

    @Test
    fun `blank name is rejected`() {
        val res = SignaturePresetValidator.validateName("   ", existing)
        assertTrue(res is SignaturePresetNameValidation.Invalid)
    }

    @Test
    fun `single character name is rejected`() {
        val res = SignaturePresetValidator.validateName("A", existing)
        assertTrue(res is SignaturePresetNameValidation.Invalid)
    }

    @Test
    fun `exact duplicate name is rejected`() {
        val res = SignaturePresetValidator.validateName("Official Sign", existing)
        assertTrue(res is SignaturePresetNameValidation.Invalid)
        assertTrue((res as SignaturePresetNameValidation.Invalid).reason.contains("already exists"))
    }

    @Test
    fun `case-insensitive and whitespace-padded duplicate name is rejected`() {
        val res = SignaturePresetValidator.validateName("  official   sign  ", existing)
        assertTrue(res is SignaturePresetNameValidation.Invalid)
        assertTrue((res as SignaturePresetNameValidation.Invalid).reason.contains("already exists"))
    }

    @Test
    fun `too long name is rejected`() {
        val res = SignaturePresetValidator.validateName("X".repeat(41), existing)
        assertTrue(res is SignaturePresetNameValidation.Invalid)
    }

    @Test
    fun `unique trimmed name is accepted`() {
        val res = SignaturePresetValidator.validateName("  Bank  Signature ", existing)
        assertTrue(res is SignaturePresetNameValidation.Valid)
        assertEquals("Bank Signature", (res as SignaturePresetNameValidation.Valid).normalizedName)
    }
}
