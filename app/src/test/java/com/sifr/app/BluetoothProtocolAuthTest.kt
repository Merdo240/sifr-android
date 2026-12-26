package com.sifr.app

import com.sifr.app.bluetooth.authentication.PeerAuthProtocol
import com.sifr.app.bluetooth.protocol.WireFrameCodec
import com.sifr.app.core.constants.SyncConstants
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.security.SoftwareIdentityKeyProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.concurrent.atomic.AtomicReference

class BluetoothProtocolAuthTest {

    private fun pipePair(): Pair<Pair<PipedInputStream, PipedOutputStream>, Pair<PipedInputStream, PipedOutputStream>> {
        val clientIn = PipedInputStream(64 * 1024)
        val serverOut = PipedOutputStream(clientIn)
        val serverIn = PipedInputStream(64 * 1024)
        val clientOut = PipedOutputStream(serverIn)
        return (clientIn to clientOut) to (serverIn to serverOut)
    }

    @Test
    fun `mutual ECDH ECDSA SAS handshake succeeds and produces identical SAS code`() = runBlocking {
        val clientIdentity = DeviceIdentityManager(SoftwareIdentityKeyProvider())
        val serverIdentity = DeviceIdentityManager(SoftwareIdentityKeyProvider())
        val clientAuth = PeerAuthProtocol(clientIdentity)
        val serverAuth = PeerAuthProtocol(serverIdentity)

        val (clientStreams, serverStreams) = pipePair()
        val clientSas = AtomicReference<String>()
        val serverSas = AtomicReference<String>()

        val clientDeferred = async(kotlinx.coroutines.Dispatchers.IO) {
            clientAuth.performHandshake(
                inputStream = clientStreams.first,
                outputStream = clientStreams.second,
                role = PeerAuthProtocol.Role.CLIENT,
                localDeviceName = "Phone A",
                isPeerAlreadyTrusted = { _, _ -> false },
                awaitUserSasConfirmation = { _, _, sas ->
                    clientSas.set(sas)
                    true
                }
            )
        }

        val serverDeferred = async(kotlinx.coroutines.Dispatchers.IO) {
            serverAuth.performHandshake(
                inputStream = serverStreams.first,
                outputStream = serverStreams.second,
                role = PeerAuthProtocol.Role.SERVER,
                localDeviceName = "Phone B",
                isPeerAlreadyTrusted = { _, _ -> false },
                awaitUserSasConfirmation = { _, _, sas ->
                    serverSas.set(sas)
                    true
                }
            )
        }

        val clientOutcome = clientDeferred.await() as PeerAuthProtocol.AuthOutcome.Authenticated
        val serverOutcome = serverDeferred.await() as PeerAuthProtocol.AuthOutcome.Authenticated

        assertEquals(clientSas.get(), serverSas.get())
        assertEquals(6, clientSas.get().length)
        assertTrue(clientOutcome.wasNewlyTrusted)
        assertTrue(serverOutcome.wasNewlyTrusted)

        // Verify encrypted bidirectional framing
        clientOutcome.session.sendEncrypted("مرحبا".toByteArray(Charsets.UTF_8))
        val receivedOnServer = serverOutcome.session.receiveEncrypted().toString(Charsets.UTF_8)
        assertEquals("مرحبا", receivedOnServer)

        serverOutcome.session.sendEncrypted("أهلا بك".toByteArray(Charsets.UTF_8))
        val receivedOnClient = clientOutcome.session.receiveEncrypted().toString(Charsets.UTF_8)
        assertEquals("أهلا بك", receivedOnClient)

        clientOutcome.session.close()
        serverOutcome.session.close()
    }

    @Test
    fun `rejected SAS on either device aborts authentication`() = runBlocking {
        val clientAuth = PeerAuthProtocol(DeviceIdentityManager(SoftwareIdentityKeyProvider()))
        val serverAuth = PeerAuthProtocol(DeviceIdentityManager(SoftwareIdentityKeyProvider()))
        val (clientStreams, serverStreams) = pipePair()

        val clientDeferred = async(kotlinx.coroutines.Dispatchers.IO) {
            clientAuth.performHandshake(
                inputStream = clientStreams.first,
                outputStream = clientStreams.second,
                role = PeerAuthProtocol.Role.CLIENT,
                localDeviceName = "A",
                isPeerAlreadyTrusted = { _, _ -> false },
                awaitUserSasConfirmation = { _, _, _ -> true }
            )
        }

        val serverDeferred = async(kotlinx.coroutines.Dispatchers.IO) {
            serverAuth.performHandshake(
                inputStream = serverStreams.first,
                outputStream = serverStreams.second,
                role = PeerAuthProtocol.Role.SERVER,
                localDeviceName = "B",
                isPeerAlreadyTrusted = { _, _ -> false },
                awaitUserSasConfirmation = { _, _, _ -> false }
            )
        }

        assertTrue(clientDeferred.await() is PeerAuthProtocol.AuthOutcome.Rejected)
        assertTrue(serverDeferred.await() is PeerAuthProtocol.AuthOutcome.Rejected)
    }

    @Test(expected = WireFrameCodec.FrameProtocolException::class)
    fun `wire codec rejects oversized frame length`() {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).writeInt(SyncConstants.MAX_FRAME_SIZE_BYTES + 1)
        WireFrameCodec.readFrame(ByteArrayInputStream(out.toByteArray()))
    }
}
