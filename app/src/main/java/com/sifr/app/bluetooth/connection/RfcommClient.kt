package com.sifr.app.bluetooth.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import com.sifr.app.core.constants.SyncConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Initiates an RFCOMM client connection to a chosen paired/discovered device.
 * Cancels ongoing discovery first as required by Android Bluetooth guidelines.
 */
class RfcommClient(
    private val adapter: BluetoothAdapter
) {
    @Volatile
    private var activeSocket: BluetoothSocket? = null

    @SuppressLint("MissingPermission")
    suspend fun connect(
        address: String,
        timeoutMs: Long = SyncConstants.CONNECT_TIMEOUT_MS
    ): RfcommTransport = withContext(Dispatchers.IO) {
        if (!BluetoothAdapter.checkBluetoothAddress(address)) {
            throw IOException("عنوان البلوتوث غير صالح")
        }
        val device = adapter.getRemoteDevice(address)
            ?: throw IOException("تعذر الوصول إلى الجهاز المحدد")

        runCatching {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
        }

        val socket = device.createRfcommSocketToServiceRecord(SyncConstants.SIFR_SERVICE_UUID)
        activeSocket = socket
        try {
            // Bounded wait using socket close fallback on coroutine cancellation
            socket.connect()
            AndroidRfcommTransport(
                socket = socket,
                remoteAddress = device.address,
                remoteName = runCatching { device.name }.getOrNull()
            )
        } catch (ex: Exception) {
            runCatching { socket.close() }
            if (activeSocket === socket) activeSocket = null
            throw IOException("تعذر الاتصال بالجهاز. تأكد أن تطبيق صِفر مفتوح وفي وضع الاستقبال على الجهاز الآخر.", ex)
        }
    }

    fun cancelPendingConnect() {
        val current = activeSocket
        activeSocket = null
        runCatching { current?.close() }
    }
}
