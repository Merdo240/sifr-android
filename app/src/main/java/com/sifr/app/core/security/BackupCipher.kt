package com.sifr.app.core.security

import com.sifr.app.core.constants.SecurityConstants
import java.util.Base64
import javax.crypto.AEADBadTagException

/**
 * Encrypts and decrypts portable backup payloads using PBKDF2-HMAC-SHA256 + AES-256-GCM.
 * No encryption keys are ever stored in source code or on disk.
 */
object BackupCipher {

    data class EncryptedBlob(
        val algorithm: String,
        val kdf: String,
        val iterations: Int,
        val saltBase64: String,
        val ivBase64: String,
        val ciphertextBase64: String
    )

    class WrongPassphraseOrCorruptException(message: String, cause: Throwable? = null) :
        Exception(message, cause)

    fun encrypt(
        plaintext: ByteArray,
        passphrase: CharArray,
        associatedData: ByteArray,
        iterations: Int = SecurityConstants.PBKDF2_ITERATIONS
    ): EncryptedBlob {
        val salt = CryptoManager.randomBytes(SecurityConstants.SALT_SIZE_BYTES)
        val iv = CryptoManager.randomBytes(SecurityConstants.GCM_IV_SIZE_BYTES)
        val key = CryptoManager.deriveAesKeyFromPassphrase(passphrase, salt, iterations)
        val keyBytes = key.encoded
        return try {
            val ciphertext = CryptoManager.encryptAesGcm(keyBytes, iv, plaintext, associatedData)
            EncryptedBlob(
                algorithm = SecurityConstants.AES_TRANSFORMATION,
                kdf = SecurityConstants.KDF_ALGORITHM,
                iterations = iterations,
                saltBase64 = Base64.getEncoder().encodeToString(salt),
                ivBase64 = Base64.getEncoder().encodeToString(iv),
                ciphertextBase64 = Base64.getEncoder().encodeToString(ciphertext)
            )
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decrypt(
        blob: EncryptedBlob,
        passphrase: CharArray,
        associatedData: ByteArray
    ): ByteArray {
        val salt = Base64.getDecoder().decode(blob.saltBase64)
        val iv = Base64.getDecoder().decode(blob.ivBase64)
        val ciphertext = Base64.getDecoder().decode(blob.ciphertextBase64)
        val key = CryptoManager.deriveAesKeyFromPassphrase(passphrase, salt, blob.iterations)
        val keyBytes = key.encoded
        return try {
            CryptoManager.decryptAesGcm(keyBytes, iv, ciphertext, associatedData)
        } catch (ex: AEADBadTagException) {
            throw WrongPassphraseOrCorruptException(
                "كلمة المرور غير صحيحة أو تم تعديل ملف النسخة الاحتياطية",
                ex
            )
        } catch (ex: Exception) {
            throw WrongPassphraseOrCorruptException(
                "تعذر فك تشفير النسخة الاحتياطية",
                ex
            )
        } finally {
            keyBytes.fill(0)
        }
    }
}
