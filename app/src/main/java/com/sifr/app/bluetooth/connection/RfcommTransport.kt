package com.sifr.app.bluetooth.connection

import android.bluetooth.BluetoothSocket
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream

interface RfcommTransport : Closeable {
    val remoteAddress: String
    val remoteName: String?
    val inputStream: InputStream
    val outputStream: OutputStream
    val isConnected: Boolean
}

class AndroidRfcommTransport(
    private val socket: BluetoothSocket,
    override val remoteAddress: String,
    override val remoteName: String?
) : RfcommTransport {
    override val inputStream: InputStream get() = socket.inputStream
    override val outputStream: OutputStream get() = socket.outputStream
    override val isConnected: Boolean get() = socket.isConnected

    override fun close() {
        runCatching { socket.close() }
    }
}
