package com.sifr.app.bluetooth.authentication

import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.core.security.CryptoManager

object PairingCodeFormatter {
    fun formatForDisplay(sixDigitCode: String): String {
        val digits = sixDigitCode.filter { it.isDigit() }.take(6).padStart(6, '0')
        return "${digits.substring(0, 3)} ${digits.substring(3, 6)}"
    }

    fun deriveSessionKeysAndSas(
        sharedSecret: ByteArray,
        transcriptHash: ByteArray,
        clientNonce: ByteArray,
        serverNonce: ByteArray
    ): DerivedSessionMaterial {
        val salt = CryptoManager.sha256(clientNonce, serverNonce)
        val c2sKey = CryptoManager.hkdfSha256(
            ikm = sharedSecret,
            salt = salt,
            info = (SecurityConstants.HKDF_INFO_CLIENT_KEY).toByteArray(Charsets.UTF_8) + transcriptHash,
            outputLengthBytes = SecurityConstants.AES_KEY_SIZE_BYTES
        )
        val s2cKey = CryptoManager.hkdfSha256(
            ikm = sharedSecret,
            salt = salt,
            info = (SecurityConstants.HKDF_INFO_SERVER_KEY).toByteArray(Charsets.UTF_8) + transcriptHash,
            outputLengthBytes = SecurityConstants.AES_KEY_SIZE_BYTES
        )
        val confirmKey = CryptoManager.hkdfSha256(
            ikm = sharedSecret,
            salt = salt,
            info = (SecurityConstants.HKDF_INFO_CONFIRM_KEY).toByteArray(Charsets.UTF_8) + transcriptHash,
            outputLengthBytes = SecurityConstants.AES_KEY_SIZE_BYTES
        )
        val sasRaw = CryptoManager.hkdfSha256(
            ikm = sharedSecret,
            salt = salt,
            info = (SecurityConstants.HKDF_INFO_SAS_CODE).toByteArray(Charsets.UTF_8) + transcriptHash,
            outputLengthBytes = 4
        )
        val sasCode = CryptoManager.formatSasCode(sasRaw)
        salt.fill(0)
        sasRaw.fill(0)
        return DerivedSessionMaterial(
            clientToServerKey = c2sKey,
            serverToClientKey = s2cKey,
            confirmKey = confirmKey,
            sasCode = sasCode
        )
    }

    class DerivedSessionMaterial(
        val clientToServerKey: ByteArray,
        val serverToClientKey: ByteArray,
        val confirmKey: ByteArray,
        val sasCode: String
    ) {
        fun wipe() {
            clientToServerKey.fill(0)
            serverToClientKey.fill(0)
            confirmKey.fill(0)
        }
    }
}
