package com.arijeet.cleanscan.core.data.repository

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.arijeet.cleanscan.core.domain.model.SignaturePreset
import com.arijeet.cleanscan.core.domain.model.SignaturePresetNameValidation
import com.arijeet.cleanscan.core.domain.model.SignaturePresetValidator
import com.arijeet.cleanscan.core.domain.repository.SignaturePresetRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardware-backed Android Keystore AES-256-GCM storage for reusable Signature Presets.
 *
 * Isolation guarantees:
 * - Dedicated Keystore alias (`cleanscan_sig_presets_aes256`), separate from Biometric Vault PDFs.
 * - Dedicated private no-backup directory (`noBackupFilesDir/signature_presets`), separate from `vault/`.
 * - Never writes to Room `documents` table — Vault PDFs and Signature Presets can never overlap.
 * - Both the preset index (`presets_index.enc`) and each signature image (`<id>.sigenc`) are
 *   encrypted at rest with fresh random IVs and 128-bit GCM authentication tags.
 */
@Singleton
class EncryptedSignaturePresetRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) : SignaturePresetRepository {

    private val mutex = Mutex()
    private val presetDir: File
        get() = File(context.noBackupFilesDir, PRESETS_DIR_NAME).apply { mkdirs() }
    private val indexFile: File
        get() = File(presetDir, INDEX_FILE_NAME)

    private val presetsFlow = MutableStateFlow<List<SignaturePreset>>(readIndexSafely())

    override fun observePresets(): Flow<List<SignaturePreset>> = presetsFlow.asStateFlow()

    override suspend fun savePreset(name: String, pngBytes: ByteArray): SignaturePreset =
        withContext(Dispatchers.IO) {
            require(pngBytes.isNotEmpty()) { "Cannot save an empty signature" }
            mutex.withLock {
                val current = readIndexSafely()
                val validation = SignaturePresetValidator.validateName(name, current)
                if (validation is SignaturePresetNameValidation.Invalid) {
                    throw IllegalArgumentException(validation.reason)
                }
                val cleanName = (validation as SignaturePresetNameValidation.Valid).normalizedName
                val id = UUID.randomUUID().toString()
                val blobFile = File(presetDir, "$id$BLOB_SUFFIX")
                val tmpBlob = File(presetDir, "$id$BLOB_SUFFIX.tmp")

                val encryptedBlob = encryptBytes(pngBytes)
                tmpBlob.writeBytes(encryptedBlob)
                if (blobFile.exists()) blobFile.delete()
                check(tmpBlob.renameTo(blobFile)) { "Failed to commit encrypted signature preset" }

                val preset = SignaturePreset(
                    id = id,
                    name = cleanName,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
                val updated = listOf(preset) + current
                writeIndexAtomically(updated)
                presetsFlow.value = updated
                preset
            }
        }

    override suspend fun loadPresetPngBytes(presetId: String): ByteArray? =
        withContext(Dispatchers.IO) {
            val safeId = presetId.filter { it.isLetterOrDigit() || it == '-' }
            if (safeId.isBlank()) return@withContext null
            val blobFile = File(presetDir, "$safeId$BLOB_SUFFIX")
            if (!blobFile.exists() || blobFile.length() <= 16L) return@withContext null
            runCatching { decryptBytes(blobFile.readBytes()) }.getOrNull()
        }

    override suspend fun deletePreset(presetId: String) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = readIndexSafely()
                val updated = current.filterNot { it.id == presetId }
                writeIndexAtomically(updated)

                val safeId = presetId.filter { it.isLetterOrDigit() || it == '-' }
                if (safeId.isNotBlank()) {
                    val blobFile = File(presetDir, "$safeId$BLOB_SUFFIX")
                    secureDeleteFile(blobFile)
                }
                presetsFlow.value = updated
            }
        }

    private fun readIndexSafely(): List<SignaturePreset> {
        val file = indexFile
        if (!file.exists() || file.length() <= 16L) return emptyList()
        return runCatching {
            val plainJson = decryptBytes(file.readBytes()).toString(Charsets.UTF_8)
            json.decodeFromString<List<SignaturePreset>>(plainJson)
                .filter { preset ->
                    val safeId = preset.id.filter { it.isLetterOrDigit() || it == '-' }
                    safeId.isNotBlank() && File(presetDir, "$safeId$BLOB_SUFFIX").exists()
                }
        }.getOrDefault(emptyList())
    }

    private fun writeIndexAtomically(presets: List<SignaturePreset>) {
        val raw = json.encodeToString(presets).toByteArray(Charsets.UTF_8)
        val encrypted = encryptBytes(raw)
        val tmp = File(presetDir, "$INDEX_FILE_NAME.tmp")
        tmp.writeBytes(encrypted)
        if (indexFile.exists()) indexFile.delete()
        check(tmp.renameTo(indexFile)) { "Failed to commit encrypted signature index" }
    }

    private fun secureDeleteFile(file: File) {
        if (!file.exists()) return
        runCatching {
            val len = file.length().coerceAtMost(8L * 1024L * 1024L).toInt()
            if (len > 0) {
                file.writeBytes(ByteArray(len))
            }
            file.delete()
        }
    }

    private fun encryptBytes(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainBytes)
        return ByteArrayOutputStream(1 + iv.size + cipherBytes.size).use { out ->
            out.write(iv.size)
            out.write(iv)
            out.write(cipherBytes)
            out.toByteArray()
        }
    }

    private fun decryptBytes(payload: ByteArray): ByteArray {
        require(payload.size > 16) { "Encrypted payload too short" }
        val ivLen = payload[0].toInt() and 0xFF
        require(ivLen in 12..16 && payload.size > 1 + ivLen) { "Invalid IV length: $ivLen" }
        val iv = payload.copyOfRange(1, 1 + ivLen)
        val cipherBytes = payload.copyOfRange(1 + ivLen, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherBytes)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private companion object {
        const val PRESETS_DIR_NAME = "signature_presets"
        const val INDEX_FILE_NAME = "presets_index.enc"
        const val BLOB_SUFFIX = ".sigenc"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "cleanscan_sig_presets_aes256"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
    }
}
