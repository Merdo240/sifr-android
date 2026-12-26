package com.sifr.app.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.sifr.app.core.constants.SecurityConstants
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.ECGenParameterSpec

interface IdentityKeyProvider {
    fun getOrCreateIdentityKeyPair(): KeyPair
    fun getPublicKey(): PublicKey = getOrCreateIdentityKeyPair().public
    fun getPrivateKey(): PrivateKey = getOrCreateIdentityKeyPair().private
    fun getFingerprintHex(): String = CryptoManager.fingerprintHex(getPublicKey())
}

/**
 * Hardware-backed (when available) AndroidKeyStore provider for the device's
 * long-term EC P-256 identity keypair used during mutual peer authentication.
 */
class AndroidKeystoreIdentityProvider : IdentityKeyProvider {

    private val lock = Any()

    override fun getOrCreateIdentityKeyPair(): KeyPair {
        synchronized(lock) {
            val keyStore = KeyStore.getInstance(SecurityConstants.KEYSTORE_PROVIDER).apply {
                load(null)
            }
            val alias = SecurityConstants.DEVICE_IDENTITY_KEY_ALIAS
            val existingPrivate = keyStore.getKey(alias, null) as? PrivateKey
            val existingPublic = keyStore.getCertificate(alias)?.publicKey
            if (existingPrivate != null && existingPublic != null) {
                return KeyPair(existingPublic, existingPrivate)
            }

            val generator = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_EC,
                SecurityConstants.KEYSTORE_PROVIDER
            )
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec(SecurityConstants.EC_CURVE_NAME))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
            generator.initialize(spec)
            return generator.generateKeyPair()
        }
    }
}

/**
 * Software EC P-256 key provider strictly for unit tests outside AndroidKeyStore.
 */
class SoftwareIdentityKeyProvider(
    private val keyPair: KeyPair = CryptoManager.generateEphemeralEcKeyPair()
) : IdentityKeyProvider {
    override fun getOrCreateIdentityKeyPair(): KeyPair = keyPair
}
