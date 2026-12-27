package com.arijeet.cleanscan.core.engine.media

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.arijeet.cleanscan.core.domain.engine.CryptoVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardware-backed Android Keystore AES-256-GCM local vault (zero hardcoded keys).
 */
@Singleton
class AndroidKeystoreCryptoVault @Inject constructor() : CryptoVault {

    override suspend fun encryptFile(sourcePath: String, vaultDestPath: String): Long =
        withContext(Dispatchers.IO) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv

            val plainBytes = File(sourcePath).readBytes()
            val cipherBytes = cipher.doFinal(plainBytes)

            val dest = File(vaultDestPath).apply { parentFile?.mkdirs() }
            FileOutputStream(dest).use { out ->
                out.write(iv.size)
                out.write(iv)
                out.write(cipherBytes)
            }
            dest.length()
        }

    override suspend fun decryptToTempFile(vaultSourcePath: String, tempDestPath: String): Long =
        withContext(Dispatchers.IO) {
            val (iv, cipherBytes) = FileInputStream(vaultSourcePath).use { input ->
                val ivLen = input.read()
                require(ivLen in 12..16) { "Invalid vault header IV length: $ivLen" }
                val ivBuf = ByteArray(ivLen)
                input.read(ivBuf)
                val rest = input.readBytes()
                ivBuf to rest
            }

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(cipherBytes)

            val dest = File(tempDestPath).apply { parentFile?.mkdirs() }
            dest.writeBytes(plainBytes)
            dest.length()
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
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "cleanscan_kyc_vault_aes256"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
    }
}
