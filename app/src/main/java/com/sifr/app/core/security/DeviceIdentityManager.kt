package com.sifr.app.core.security

import java.security.PublicKey

data class LocalDeviceIdentity(
    val deviceId: String,
    val publicKeyBase64: String,
    val fingerprintHex: String,
    val publicKey: PublicKey
) {
    val fingerprintShort: String
        get() = fingerprintHex.take(12).chunked(4).joinToString(" ")
}

class DeviceIdentityManager(
    private val identityKeyProvider: IdentityKeyProvider
) {
    fun getLocalIdentity(): LocalDeviceIdentity {
        val pair = identityKeyProvider.getOrCreateIdentityKeyPair()
        val fingerprint = CryptoManager.fingerprintHex(pair.public)
        return LocalDeviceIdentity(
            deviceId = "sifr-${fingerprint.take(16)}",
            publicKeyBase64 = CryptoManager.encodePublicKeyBase64(pair.public),
            fingerprintHex = fingerprint,
            publicKey = pair.public
        )
    }

    fun sign(data: ByteArray): ByteArray {
        return CryptoManager.signEcdsa(identityKeyProvider.getPrivateKey(), data)
    }
}
