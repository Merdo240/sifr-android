package com.sifr.app.bluetooth.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothServerSocket
import com.sifr.app.core.constants.SyncConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Temporarily hosts an encrypted RFCOMM listening socket using Sifr's dedicated UUID.
 * Closes cleanly on timeout, cancellation, or connection handoff.
 */
class RfcommServer(
    private val adapter: BluetoothAdapter
) {
    @Volatile
    private var serverSocket: BluetoothServerSocket? = null

    @SuppressLint("MissingPermission")
    suspend fun acceptConnection(timeoutMs: Long = SyncConstants.ACCEPT_TIMEOUT_MS): RfcommTransport =
        withContext(Dispatchers.IO) {
            close()
            val listening = adapter.listenUsingRfcommWithServiceRecord(
                SyncConstants.SIFR_SERVICE_NAME,
                SyncConstants.SIFR_SERVICE_UUID
            )
            serverSocket = listening
            try {
                val socket = listening.accept(timeoutMs.toInt())
                    ?: throw IOException("انتهت مهلة انتظار الاتصال")
                val remoteDevice = socket.remoteDevice
                AndroidRfcommTransport(
                    socket = socket,
                    remoteAddress = remoteDevice?.address.orEmpty(),
                    remoteName = runCatching { remoteDevice?.name }.getOrNull()
                )
            } finally {
                close()
            }
        }

    fun close() {
        val current = serverSocket
        serverSocket = null
        runCatching { current?.close() }
    }
}
