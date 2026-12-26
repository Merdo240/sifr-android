package com.sifr.app.core.security

import com.sifr.app.core.constants.SecurityConstants
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Standard JCA/JCE cryptographic primitives (no custom algorithms).
 * Supports ECDH (secp256r1), ECDSA-SHA256, HKDF-SHA256 (RFC 5869),
 * HMAC-SHA256, AES-256-GCM, and PBKDF2-HMAC-SHA256.
 */
object CryptoManager {

    private val secureRandom = SecureRandom()

    fun randomBytes(length: Int): ByteArray {
        val bytes = ByteArray(length)
        secureRandom.nextBytes(bytes)
        return bytes
    }

    fun generateEphemeralEcKeyPair(): KeyPair {
        val generator = KeyPairGenerator.getInstance(SecurityConstants.EC_ALGORITHM)
        generator.initialize(ECGenParameterSpec(SecurityConstants.EC_CURVE_NAME), secureRandom)
        return generator.generateKeyPair()
    }

    fun decodeEcPublicKey(base64X509: String): PublicKey {
        val keyBytes = Base64.getDecoder().decode(base64X509)
        return decodeEcPublicKey(keyBytes)
    }

    fun decodeEcPublicKey(encodedX509: ByteArray): PublicKey {
        val spec = X509EncodedKeySpec(encodedX509)
        return KeyFactory.getInstance(SecurityConstants.EC_ALGORITHM).generatePublic(spec)
    }

    fun encodePublicKeyBase64(publicKey: PublicKey): String {
        return Base64.getEncoder().encodeToString(publicKey.encoded)
    }

    fun sha256(vararg parts: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance(SecurityConstants.HASH_ALGORITHM)
        for (part in parts) {
            digest.update(part)
        }
        return digest.digest()
    }

    fun sha256Hex(bytes: ByteArray): String {
        return sha256(bytes).joinToString("") { "%02x".format(it) }
    }

    fun fingerprintHex(publicKey: PublicKey): String = sha256Hex(publicKey.encoded)

    fun computeEcdhSharedSecret(privateKey: PrivateKey, peerPublicKey: PublicKey): ByteArray {
        val agreement = KeyAgreement.getInstance(SecurityConstants.ECDH_ALGORITHM)
        agreement.init(privateKey)
        agreement.doPhase(peerPublicKey, true)
        return agreement.generateSecret()
    }

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance(SecurityConstants.HMAC_ALGORITHM)
        mac.init(SecretKeySpec(key, SecurityConstants.HMAC_ALGORITHM))
        return mac.doFinal(data)
    }

    /**
     * HKDF-SHA256 (RFC 5869) extract + expand.
     */
    fun hkdfSha256(
        ikm: ByteArray,
        salt: ByteArray,
        info: ByteArray,
        outputLengthBytes: Int
    ): ByteArray {
        require(outputLengthBytes in 1..(255 * 32)) { "Invalid HKDF output length" }
        val effectiveSalt = if (salt.isEmpty()) ByteArray(32) else salt
        val prk = hmacSha256(effectiveSalt, ikm)

        val result = ByteArray(outputLengthBytes)
        var t = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < outputLengthBytes) {
            val mac = Mac.getInstance(SecurityConstants.HMAC_ALGORITHM)
            mac.init(SecretKeySpec(prk, SecurityConstants.HMAC_ALGORITHM))
            mac.update(t)
            mac.update(info)
            mac.update(counter.toByte())
            t = mac.doFinal()
            val copyLen = minOf(t.size, outputLengthBytes - offset)
            System.arraycopy(t, 0, result, offset, copyLen)
            offset += copyLen
            counter++
        }
        prk.fill(0)
        t.fill(0)
        return result
    }

    fun signEcdsa(privateKey: PrivateKey, data: ByteArray): ByteArray {
        val signer = Signature.getInstance(SecurityConstants.SIGNATURE_ALGORITHM)
        signer.initSign(privateKey)
        signer.update(data)
        return signer.sign()
    }

    fun verifyEcdsa(publicKey: PublicKey, data: ByteArray, signatureBytes: ByteArray): Boolean {
        return runCatching {
            val verifier = Signature.getInstance(SecurityConstants.SIGNATURE_ALGORITHM)
            verifier.initVerify(publicKey)
            verifier.update(data)
            verifier.verify(signatureBytes)
        }.getOrDefault(false)
    }

    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        return MessageDigest.isEqual(a, b)
    }

    fun encryptAesGcm(
        keyBytes: ByteArray,
        iv: ByteArray,
        plaintext: ByteArray,
        aad: ByteArray? = null
    ): ByteArray {
        require(keyBytes.size == SecurityConstants.AES_KEY_SIZE_BYTES) { "Invalid AES-256 key size" }
        require(iv.size == SecurityConstants.GCM_IV_SIZE_BYTES) { "Invalid GCM IV size" }
        val cipher = Cipher.getInstance(SecurityConstants.AES_TRANSFORMATION)
        val secretKey = SecretKeySpec(keyBytes, SecurityConstants.AES_ALGORITHM)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            secretKey,
            GCMParameterSpec(SecurityConstants.GCM_TAG_BITS, iv)
        )
        if (aad != null && aad.isNotEmpty()) {
            cipher.updateAAD(aad)
        }
        return cipher.doFinal(plaintext)
    }

    fun decryptAesGcm(
        keyBytes: ByteArray,
        iv: ByteArray,
        ciphertext: ByteArray,
        aad: ByteArray? = null
    ): ByteArray {
        require(keyBytes.size == SecurityConstants.AES_KEY_SIZE_BYTES) { "Invalid AES-256 key size" }
        require(iv.size == SecurityConstants.GCM_IV_SIZE_BYTES) { "Invalid GCM IV size" }
        val cipher = Cipher.getInstance(SecurityConstants.AES_TRANSFORMATION)
        val secretKey = SecretKeySpec(keyBytes, SecurityConstants.AES_ALGORITHM)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey,
            GCMParameterSpec(SecurityConstants.GCM_TAG_BITS, iv)
        )
        if (aad != null && aad.isNotEmpty()) {
            cipher.updateAAD(aad)
        }
        return cipher.doFinal(ciphertext)
    }

    fun deriveAesKeyFromPassphrase(
        passphrase: CharArray,
        salt: ByteArray,
        iterations: Int
    ): SecretKey {
        val spec = PBEKeySpec(
            passphrase,
            salt,
            iterations,
            SecurityConstants.AES_KEY_SIZE_BYTES * 8
        )
        return try {
            val factory = SecretKeyFactory.getInstance(SecurityConstants.KDF_ALGORITHM)
            val keyBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(keyBytes, SecurityConstants.AES_ALGORITHM)
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * Generates a deterministic 12-byte GCM nonce from a 4-byte direction tag
     * and an 8-byte strictly increasing sequence counter.
     */
    fun buildSequentialGcmNonce(directionTag: Int, sequenceNumber: Long): ByteArray {
        val buffer = ByteBuffer.allocate(SecurityConstants.GCM_IV_SIZE_BYTES)
        buffer.putInt(directionTag)
        buffer.putLong(sequenceNumber)
        return buffer.array()
    }

    /**
     * Formats 4 derived bytes into a 6-digit Short Authentication String (SAS) code.
     */
    fun formatSasCode(sasBytes: ByteArray): String {
        val value = ByteBuffer.wrap(sasBytes, 0, 4).int and 0x7FFFFFFF
        val sixDigits = value % 1_000_000
        return "%06d".format(sixDigits)
    }
}
