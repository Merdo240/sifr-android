package com.sifr.app.bluetooth.authentication

import com.sifr.app.bluetooth.protocol.AuthProofMessage
import com.sifr.app.bluetooth.protocol.EncryptedEnvelope
import com.sifr.app.bluetooth.protocol.HelloMessage
import com.sifr.app.bluetooth.protocol.TrustDecisionMessage
import com.sifr.app.bluetooth.protocol.WireFrameCodec
import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.core.security.CryptoManager
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.utils.TextSanitizer
import com.sifr.app.core.validation.ProtocolValidator
import com.sifr.app.core.validation.RecordValidator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.PublicKey
import java.util.Base64

/**
 * Authenticated, forward-secret session channel over Bluetooth Classic RFCOMM.
 *
 * Protocol:
 * 1. Exchange Hello (identity EC pubkey, ephemeral ECDH EC pubkey, 32-byte random nonce).
 * 2. Derive distinct C2S/S2C AES-256-GCM keys, confirm key, and 6-digit SAS code via ECDH + HKDF-SHA256.
 * 3. Mutual challenge-response via ECDSA-SHA256 signature over full transcript + HMAC-SHA256 confirmation.
 * 4. If peer fingerprint is unknown (first pairing), callback suspends for explicit user SAS confirmation
 *    on BOTH devices before exchanging any record data.
 * 5. All subsequent messages use AES-256-GCM with monotonic sequence nonces and direction-bound AAD.
 */
class PeerAuthProtocol(
    private val identityManager: DeviceIdentityManager,
    private val json: Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
    }
) {
    enum class Role(val sendTag: Int, val recvTag: Int) {
        CLIENT(sendTag = 0x43325331, recvTag = 0x53324331), // "C2S1" / "S2C1"
        SERVER(sendTag = 0x53324331, recvTag = 0x43325331)
    }

    data class PeerHelloInfo(
        val deviceId: String,
        val deviceName: String,
        val identityPublicKeyBase64: String,
        val fingerprintHex: String,
        val identityPublicKey: PublicKey
    )

    sealed interface AuthOutcome {
        data class Authenticated(
            val session: SecureChannel,
            val peer: PeerHelloInfo,
            val wasNewlyTrusted: Boolean,
            val sasCode: String
        ) : AuthOutcome

        data class Rejected(val reasonAr: String, val errorCode: String) : AuthOutcome
    }

    class SecureChannel(
        private val inputStream: InputStream,
        private val outputStream: OutputStream,
        private val role: Role,
        private val sendKey: ByteArray,
        private val recvKey: ByteArray,
        private val json: Json
    ) : Closeable {
        private var sendSeq = 0L
        private var expectedRecvSeq = 0L
        private val sendLock = Any()
        private val recvLock = Any()

        fun sendEncrypted(plaintextBytes: ByteArray) {
            synchronized(sendLock) {
                val seq = ++sendSeq
                val nonce = CryptoManager.buildSequentialGcmNonce(role.sendTag, seq)
                val aad = buildAad(role.sendTag, seq)
                val ciphertext = CryptoManager.encryptAesGcm(sendKey, nonce, plaintextBytes, aad)
                val envelope = EncryptedEnvelope(
                    sequence = seq,
                    ciphertextBase64 = Base64.getEncoder().encodeToString(ciphertext)
                )
                WireFrameCodec.writeJsonText(outputStream, json.encodeToString(envelope))
            }
        }

        fun receiveEncrypted(): ByteArray {
            synchronized(recvLock) {
                val raw = WireFrameCodec.readJsonText(inputStream)
                val envelope = json.decodeFromString<EncryptedEnvelope>(raw)
                val nextExpected = expectedRecvSeq + 1L
                if (envelope.sequence != nextExpected) {
                    throw SecurityException("Out-of-order or replayed encrypted frame detected")
                }
                expectedRecvSeq = nextExpected
                val ciphertext = Base64.getDecoder().decode(envelope.ciphertextBase64)
                val nonce = CryptoManager.buildSequentialGcmNonce(role.recvTag, envelope.sequence)
                val aad = buildAad(role.recvTag, envelope.sequence)
                return CryptoManager.decryptAesGcm(recvKey, nonce, ciphertext, aad)
            }
        }

        override fun close() {
            sendKey.fill(0)
            recvKey.fill(0)
        }

        private fun buildAad(directionTag: Int, sequence: Long): ByteArray {
            return ByteBuffer.allocate(12).putInt(directionTag).putLong(sequence).array()
        }
    }

    suspend fun performHandshake(
        inputStream: InputStream,
        outputStream: OutputStream,
        role: Role,
        localDeviceName: String,
        isPeerAlreadyTrusted: suspend (fingerprintHex: String, deviceId: String) -> Boolean,
        awaitUserSasConfirmation: suspend (peerName: String, fingerprintShort: String, sasCode: String) -> Boolean
    ): AuthOutcome {
        val localIdentity = identityManager.getLocalIdentity()
        val localEphemeral = CryptoManager.generateEphemeralEcKeyPair()
        val localNonce = CryptoManager.randomBytes(SecurityConstants.NONCE_SIZE_BYTES)
        val cleanLocalName = TextSanitizer.sanitizeDeviceName(localDeviceName)

        val localHello = HelloMessage(
            deviceId = localIdentity.deviceId,
            deviceName = cleanLocalName,
            identityPublicKeyBase64 = localIdentity.publicKeyBase64,
            ephemeralPublicKeyBase64 = CryptoManager.encodePublicKeyBase64(localEphemeral.public),
            nonceBase64 = Base64.getEncoder().encodeToString(localNonce)
        )

        // Strict ordering: client sends first, server reads first (avoids deadlocks on RFCOMM)
        val peerHello = try {
            if (role == Role.CLIENT) {
                WireFrameCodec.writeJsonText(outputStream, json.encodeToString(localHello))
                json.decodeFromString<HelloMessage>(WireFrameCodec.readJsonText(inputStream))
            } else {
                val incoming = json.decodeFromString<HelloMessage>(WireFrameCodec.readJsonText(inputStream))
                WireFrameCodec.writeJsonText(outputStream, json.encodeToString(localHello))
                incoming
            }
        } catch (ex: Exception) {
            return AuthOutcome.Rejected("انقطع الاتصال أثناء بدء المصادقة", "HELLO_IO_ERROR")
        }

        if (!ProtocolValidator.isValidMagicAndVersion(peerHello.magic, peerHello.protocolVersion)) {
            return AuthOutcome.Rejected("إصدار التطبيق في الجهاز الآخر غير متوافق", "PROTOCOL_MISMATCH")
        }
        if (!RecordValidator.isValidDeviceId(peerHello.deviceId)) {
            return AuthOutcome.Rejected("هوية الجهاز الآخر غير صالحة", "INVALID_PEER_ID")
        }
        if (peerHello.deviceId == localIdentity.deviceId) {
            return AuthOutcome.Rejected("لا يمكن المزامنة مع نفس الجهاز", "SELF_CONNECT")
        }

        val peerNonce = runCatching { Base64.getDecoder().decode(peerHello.nonceBase64) }.getOrNull()
            ?: return AuthOutcome.Rejected("بيانات التحدي الأمني تالفة", "INVALID_NONCE")
        if (peerNonce.size != SecurityConstants.NONCE_SIZE_BYTES) {
            return AuthOutcome.Rejected("حجم بيانات التحدي الأمني غير صالح", "INVALID_NONCE_SIZE")
        }

        val peerIdentityKey = runCatching {
            CryptoManager.decodeEcPublicKey(peerHello.identityPublicKeyBase64)
        }.getOrElse {
            return AuthOutcome.Rejected("مفتاح هوية الجهاز الآخر غير صالح", "INVALID_ID_KEY")
        }

        val peerEphemeralKey = runCatching {
            CryptoManager.decodeEcPublicKey(peerHello.ephemeralPublicKeyBase64)
        }.getOrElse {
            return AuthOutcome.Rejected("مفتاح الجلسة المؤقت للجهاز الآخر غير صالح", "INVALID_EPH_KEY")
        }

        val peerFingerprint = CryptoManager.fingerprintHex(peerIdentityKey)
        val expectedPeerIdPrefix = "sifr-${peerFingerprint.take(16)}"
        if (peerHello.deviceId != expectedPeerIdPrefix) {
            return AuthOutcome.Rejected("تعارض بين معرّف الجهاز وبصمة مفتاحه", "ID_KEY_MISMATCH")
        }

        val sharedSecret = try {
            CryptoManager.computeEcdhSharedSecret(localEphemeral.private, peerEphemeralKey)
        } catch (ex: Exception) {
            return AuthOutcome.Rejected("فشل إنشاء القناة المشفرة المشتركة", "ECDH_FAILED")
        }

        val (clientHello, serverHello) = if (role == Role.CLIENT) {
            localHello to peerHello
        } else {
            peerHello to localHello
        }
        val (clientNonce, serverNonce) = if (role == Role.CLIENT) {
            localNonce to peerNonce
        } else {
            peerNonce to localNonce
        }

        val transcriptHash = CryptoManager.sha256(
            clientNonce,
            serverNonce,
            clientHello.ephemeralPublicKeyBase64.toByteArray(Charsets.UTF_8),
            serverHello.ephemeralPublicKeyBase64.toByteArray(Charsets.UTF_8),
            clientHello.identityPublicKeyBase64.toByteArray(Charsets.UTF_8),
            serverHello.identityPublicKeyBase64.toByteArray(Charsets.UTF_8),
            clientHello.deviceId.toByteArray(Charsets.UTF_8),
            serverHello.deviceId.toByteArray(Charsets.UTF_8)
        )

        val derived = PairingCodeFormatter.deriveSessionKeysAndSas(
            sharedSecret = sharedSecret,
            transcriptHash = transcriptHash,
            clientNonce = clientNonce,
            serverNonce = serverNonce
        )
        sharedSecret.fill(0)

        val myProofLabel = if (role == Role.CLIENT) "CLIENT-PROOF" else "SERVER-PROOF"
        val peerProofLabel = if (role == Role.CLIENT) "SERVER-PROOF" else "CLIENT-PROOF"
        val mySignInput = transcriptHash + myProofLabel.toByteArray(Charsets.UTF_8)
        val peerSignInput = transcriptHash + peerProofLabel.toByteArray(Charsets.UTF_8)

        val myProof = AuthProofMessage(
            signatureBase64 = Base64.getEncoder().encodeToString(identityManager.sign(mySignInput)),
            confirmMacBase64 = Base64.getEncoder().encodeToString(
                CryptoManager.hmacSha256(derived.confirmKey, mySignInput)
            )
        )

        val peerProof = try {
            if (role == Role.CLIENT) {
                WireFrameCodec.writeJsonText(outputStream, json.encodeToString(myProof))
                json.decodeFromString<AuthProofMessage>(WireFrameCodec.readJsonText(inputStream))
            } else {
                val incoming = json.decodeFromString<AuthProofMessage>(WireFrameCodec.readJsonText(inputStream))
                WireFrameCodec.writeJsonText(outputStream, json.encodeToString(myProof))
                incoming
            }
        } catch (ex: Exception) {
            derived.wipe()
            return AuthOutcome.Rejected("انقطع الاتصال أثناء التحقق من التوقيع", "PROOF_IO_ERROR")
        }

        val peerSig = runCatching { Base64.getDecoder().decode(peerProof.signatureBase64) }.getOrNull()
        val peerMac = runCatching { Base64.getDecoder().decode(peerProof.confirmMacBase64) }.getOrNull()
        if (peerSig == null || peerMac == null) {
            derived.wipe()
            return AuthOutcome.Rejected("بيانات إثبات الهوية غير صالحة", "PROOF_MALFORMED")
        }

        val sigValid = CryptoManager.verifyEcdsa(peerIdentityKey, peerSignInput, peerSig)
        val expectedMac = CryptoManager.hmacSha256(derived.confirmKey, peerSignInput)
        val macValid = CryptoManager.constantTimeEquals(peerMac, expectedMac)
        if (!sigValid || !macValid) {
            derived.wipe()
            return AuthOutcome.Rejected("فشل التحقق من هوية الجهاز الآخر — تم رفض الاتصال", "AUTH_FAILED")
        }

        val cleanPeerName = TextSanitizer.sanitizeDeviceName(peerHello.deviceName)
        val fingerprintShort = peerFingerprint.take(12).chunked(4).joinToString(" ")
        val alreadyTrusted = isPeerAlreadyTrusted(peerFingerprint, peerHello.deviceId)
        var newlyTrusted = false

        if (!alreadyTrusted) {
            val localAccepted = awaitUserSasConfirmation(cleanPeerName, fingerprintShort, derived.sasCode)
            val peerDecision = try {
                if (role == Role.CLIENT) {
                    WireFrameCodec.writeJsonText(
                        outputStream,
                        json.encodeToString(TrustDecisionMessage(localAccepted))
                    )
                    json.decodeFromString<TrustDecisionMessage>(WireFrameCodec.readJsonText(inputStream))
                } else {
                    val incoming = json.decodeFromString<TrustDecisionMessage>(
                        WireFrameCodec.readJsonText(inputStream)
                    )
                    WireFrameCodec.writeJsonText(
                        outputStream,
                        json.encodeToString(TrustDecisionMessage(localAccepted))
                    )
                    incoming
                }
            } catch (ex: Exception) {
                derived.wipe()
                return AuthOutcome.Rejected("انقطع الاتصال أثناء انتظار تأكيد رمز الأمان", "SAS_IO_ERROR")
            }

            if (!localAccepted || !peerDecision.accepted) {
                derived.wipe()
                return AuthOutcome.Rejected("تم رفض الاقتران الأمني من أحد الجهازين", "SAS_REJECTED")
            }
            newlyTrusted = true
        }

        val sendKey = if (role == Role.CLIENT) derived.clientToServerKey else derived.serverToClientKey
        val recvKey = if (role == Role.CLIENT) derived.serverToClientKey else derived.clientToServerKey
        derived.confirmKey.fill(0)

        val channel = SecureChannel(
            inputStream = inputStream,
            outputStream = outputStream,
            role = role,
            sendKey = sendKey,
            recvKey = recvKey,
            json = json
        )

        return AuthOutcome.Authenticated(
            session = channel,
            peer = PeerHelloInfo(
                deviceId = peerHello.deviceId,
                deviceName = cleanPeerName,
                identityPublicKeyBase64 = peerHello.identityPublicKeyBase64,
                fingerprintHex = peerFingerprint,
                identityPublicKey = peerIdentityKey
            ),
            wasNewlyTrusted = newlyTrusted,
            sasCode = derived.sasCode
        )
    }
}
