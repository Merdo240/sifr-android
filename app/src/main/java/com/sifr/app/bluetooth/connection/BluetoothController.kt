package com.sifr.app.bluetooth.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.sifr.app.core.utils.SafeLogger
import com.sifr.app.core.utils.TextSanitizer
import com.sifr.app.domain.models.BluetoothPeerDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages Bluetooth Classic adapter state, bonded device queries, and user-initiated discovery.
 * Never enables Bluetooth silently and always respects runtime permissions.
 */
class BluetoothController(
    private val context: Context
) {
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _isSupported = MutableStateFlow(adapter != null)
    val isSupported: StateFlow<Boolean> = _isSupported.asStateFlow()

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _hasPermissions = MutableStateFlow(false)
    val hasPermissions: StateFlow<Boolean> = _hasPermissions.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothPeerDevice>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothPeerDevice>> = _pairedDevices.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothPeerDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothPeerDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> refreshState()
                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> _isScanning.value = true
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> _isScanning.value = false
                BluetoothDevice.ACTION_FOUND -> {
                    if (!BluetoothPermissionHelper.hasConnectPermission(context)) return
                    val device: BluetoothDevice? =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(
                                BluetoothDevice.EXTRA_DEVICE,
                                BluetoothDevice::class.java
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                    if (device != null) {
                        val address = device.address ?: return
                        val name = TextSanitizer.sanitizeDeviceName(
                            runCatching { device.name }.getOrNull()
                        )
                        val isBonded = runCatching {
                            device.bondState == BluetoothDevice.BOND_BONDED
                        }.getOrDefault(false)
                        if (!isBonded) {
                            val peer = BluetoothPeerDevice(
                                name = name,
                                address = address,
                                isBonded = false
                            )
                            val current = _discoveredDevices.value
                            if (current.none { it.address == address }) {
                                _discoveredDevices.value = current + peer
                            }
                        }
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> refreshState()
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshState() {
        val currentAdapter = adapter
        _isSupported.value = currentAdapter != null
        _hasPermissions.value = BluetoothPermissionHelper.hasAllRequiredPermissions(context)
        _isEnabled.value = currentAdapter?.isEnabled == true

        if (currentAdapter == null || !_isEnabled.value || !BluetoothPermissionHelper.hasConnectPermission(context)) {
            _pairedDevices.value = emptyList()
            return
        }

        val bonded = runCatching { currentAdapter.bondedDevices.orEmpty() }
            .getOrDefault(emptySet())
            .mapNotNull { device ->
                val address = device.address ?: return@mapNotNull null
                val name = TextSanitizer.sanitizeDeviceName(runCatching { device.name }.getOrNull())
                BluetoothPeerDevice(
                    name = name,
                    address = address,
                    isBonded = true
                )
            }
            .sortedBy { it.name }

        _pairedDevices.value = bonded
    }

    fun registerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            receiverRegistered = true
        }.onFailure {
            SafeLogger.w("BT", "Failed to register receiver", it::class.simpleName)
        }
    }

    fun unregisterReceiver() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(receiver) }
        receiverRegistered = false
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        registerReceiver()
        refreshState()
        val currentAdapter = adapter ?: return
        if (!_isEnabled.value || !BluetoothPermissionHelper.hasScanPermission(context)) return
        _discoveredDevices.value = emptyList()
        runCatching {
            if (currentAdapter.isDiscovering) currentAdapter.cancelDiscovery()
            val started = currentAdapter.startDiscovery()
            _isScanning.value = started
        }.onFailure {
            _isScanning.value = false
            SafeLogger.w("BT", "Discovery start failed", it::class.simpleName)
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        val currentAdapter = adapter ?: return
        if (!BluetoothPermissionHelper.hasScanPermission(context)) {
            _isScanning.value = false
            return
        }
        runCatching {
            if (currentAdapter.isDiscovering) currentAdapter.cancelDiscovery()
        }
        _isScanning.value = false
    }

    @SuppressLint("MissingPermission")
    fun getLocalDeviceName(): String {
        if (!BluetoothPermissionHelper.hasConnectPermission(context)) return "جهاز صِفر"
        return TextSanitizer.sanitizeDeviceName(
            runCatching { adapter?.name }.getOrNull() ?: Build.MODEL
        )
    }

    fun createServer(): RfcommServer? = adapter?.let { RfcommServer(it) }
    fun createClient(): RfcommClient? = adapter?.let { RfcommClient(it) }
}
