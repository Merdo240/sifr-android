package com.sifr.app.data.repository

import com.sifr.app.bluetooth.authentication.PairingCodeFormatter
import com.sifr.app.bluetooth.authentication.PeerAuthProtocol
import com.sifr.app.bluetooth.connection.BluetoothController
import com.sifr.app.bluetooth.connection.RfcommClient
import com.sifr.app.bluetooth.connection.RfcommServer
import com.sifr.app.bluetooth.connection.RfcommTransport
import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.core.constants.SyncConstants
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.utils.SafeLogger
import com.sifr.app.core.utils.TextSanitizer
import com.sifr.app.core.utils.TimeProvider
import com.sifr.app.data.local.dao.PeerDao
import com.sifr.app.data.local.dao.SyncLogDao
import com.sifr.app.data.local.datastore.AppPreferencesDataStore
import com.sifr.app.data.local.entities.SyncLogEntity
import com.sifr.app.data.local.entities.TrustedPeerEntity
import com.sifr.app.data.sync.SyncEngine
import com.sifr.app.domain.models.BluetoothConnectionState
import com.sifr.app.domain.models.BluetoothPeerDevice
import com.sifr.app.domain.models.SyncLogSummary
import com.sifr.app.domain.models.SyncProgress
import com.sifr.app.domain.models.SyncStateKind
import com.sifr.app.domain.models.TrustedPeer
import com.sifr.app.domain.repository.RecordRepository
import com.sifr.app.domain.repository.SyncRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coordinates single-flight Bluetooth Classic RFCOMM hosting/connecting,
 * mutual ECDH+ECDSA+SAS authentication, and bidirectional transactional sync.
 */
class SyncRepositoryImpl(
    private val bluetoothController: BluetoothController,
    private val authProtocol: PeerAuthProtocol,
    private val syncEngine: SyncEngine,
    private val identityManager: DeviceIdentityManager,
    private val peerDao: PeerDao,
    private val syncLogDao: SyncLogDao,
    private val preferencesDataStore: AppPreferencesDataStore,
    private val recordRepository: RecordRepository,
    private val timeProvider: TimeProvider
) : SyncRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionBusy = AtomicBoolean(false)

    private var activeJob: Job? = null
    private var activeServer: RfcommServer? = null
    private var activeClient: RfcommClient? = null
    private var activeTransport: RfcommTransport? = null
    private var sasDecisionDeferred: CompletableDeferred<Boolean>? = null
    private var lastTargetAddress: String? = null

    private val _connectionState = MutableStateFlow(BluetoothConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private val _syncProgress = MutableStateFlow(SyncProgress())
    override val syncProgress: StateFlow<SyncProgress> = _syncProgress.asStateFlow()

    private val trustedPeersFlow: StateFlow<List<TrustedPeer>> = peerDao.observeTrustedPeers()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val pairedDevices: StateFlow<List<BluetoothPeerDevice>> = combine(
        bluetoothController.pairedDevices,
        trustedPeersFlow,
        _syncProgress
    ) { bonded, trusted, progress ->
        val trustedByAddr = trusted.associateBy { it.bluetoothAddress }
        bonded.map { device ->
            val trustedMatch = trustedByAddr[device.address]
            device.copy(
                isTrusted = trustedMatch != null,
                isConnected = progress.connectedDeviceAddress == device.address &&
                    progress.state in setOf(SyncStateKind.SYNCING, SyncStateKind.READY, SyncStateKind.AWAITING_VERIFICATION),
                fingerprintShort = trustedMatch?.fingerprintShort
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val discoveredDevices: StateFlow<List<BluetoothPeerDevice>> =
        bluetoothController.discoveredDevices
    override val isScanning: StateFlow<Boolean> = bluetoothController.isScanning
    override val isBluetoothEnabled: StateFlow<Boolean> = bluetoothController.isEnabled
    override val hasRequiredPermissions: StateFlow<Boolean> = bluetoothController.hasPermissions

    init {
        bluetoothController.registerReceiver()
        refreshBluetoothState()
        scope.launch {
            val lastSync = syncLogDao.getLastSuccessfulSyncTime()
            if (lastSync != null) {
                _syncProgress.value = _syncProgress.value.copy(lastSyncTimeMillis = lastSync)
            }
        }
    }

    override fun observeTrustedPeers(): Flow<List<TrustedPeer>> = trustedPeersFlow

    override fun observeRecentLogs(): Flow<List<SyncLogSummary>> =
        syncLogDao.observeRecentLogs().map { list -> list.map { it.toDomain() } }

    override fun refreshBluetoothState() {
        bluetoothController.refreshState()
        if (!bluetoothController.isSupported.value) {
            _connectionState.value = BluetoothConnectionState.UNSUPPORTED
            _syncProgress.value = _syncProgress.value.copy(
                state = SyncStateKind.ERROR,
                statusMessage = "هذا الجهاز لا يدعم البلوتوث الكلاسيكي",
                errorMessage = "البلوتوث غير متاح"
            )
            return
        }
        if (!bluetoothController.hasPermissions.value) {
            _connectionState.value = BluetoothConnectionState.PERMISSION_REQUIRED
            _syncProgress.value = _syncProgress.value.copy(
                state = SyncStateKind.UNPAIRED,
                statusMessage = "يرجى منح صلاحيات البلوتوث أولاً"
            )
            return
        }
        if (!bluetoothController.isEnabled.value) {
            _connectionState.value = BluetoothConnectionState.DISABLED
            _syncProgress.value = _syncProgress.value.copy(
                state = SyncStateKind.UNPAIRED,
                statusMessage = "البلوتوث متوقف — فعّله للمزامنة"
            )
            return
        }
        if (!sessionBusy.get()) {
            _connectionState.value = BluetoothConnectionState.DISCONNECTED
            val hasBondedOrTrusted = bluetoothController.pairedDevices.value.isNotEmpty() ||
                trustedPeersFlow.value.isNotEmpty()
            _syncProgress.value = _syncProgress.value.copy(
                state = if (hasBondedOrTrusted) SyncStateKind.READY else SyncStateKind.UNPAIRED,
                statusMessage = if (hasBondedOrTrusted) {
                    "جاهز لبدء المزامنة عبر البلوتوث"
                } else {
                    "اقترن بجهاز الشريك للبدء"
                },
                errorMessage = null
            )
        }
    }

    override fun startDiscovery() = bluetoothController.startDiscovery()
    override fun stopDiscovery() = bluetoothController.stopDiscovery()

    override fun startHosting() {
        if (!ensureReadyOrReportError()) return
        if (!sessionBusy.compareAndSet(false, true)) {
            SafeLogger.d("SYNC", "Ignored duplicate host request while session active")
            return
        }
        activeJob = scope.launch {
            var transport: RfcommTransport? = null
            try {
                val server = bluetoothController.createServer()
                    ?: throw IllegalStateException("البلوتوث غير متاح")
                activeServer = server
                _connectionState.value = BluetoothConnectionState.LISTENING
                _syncProgress.value = _syncProgress.value.copy(
                    state = SyncStateKind.READY,
                    isHosting = true,
                    sentCount = 0,
                    receivedCount = 0,
                    progressFraction = null,
                    verificationCode = null,
                    errorMessage = null,
                    statusMessage = "بانتظار اتصال الجهاز الآخر..."
                )
                transport = server.acceptConnection(SyncConstants.ACCEPT_TIMEOUT_MS)
                activeTransport = transport
                runAuthenticatedSyncSession(
                    transport = transport,
                    role = PeerAuthProtocol.Role.SERVER
                )
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                reportError(ex.message ?: "انقطع الاتصال أثناء انتظار الجهاز الآخر")
            } finally {
                cleanupSession(transport)
            }
        }
    }

    override fun stopHosting() {
        disconnect()
    }

    override fun connectToDevice(address: String) {
        if (!ensureReadyOrReportError()) return
        if (!sessionBusy.compareAndSet(false, true)) {
            SafeLogger.d("SYNC", "Ignored duplicate connect request while session active")
            return
        }
        lastTargetAddress = address
        activeJob = scope.launch {
            var transport: RfcommTransport? = null
            try {
                val client = bluetoothController.createClient()
                    ?: throw IllegalStateException("البلوتوث غير متاح")
                activeClient = client
                _connectionState.value = BluetoothConnectionState.CONNECTING
                _syncProgress.value = _syncProgress.value.copy(
                    state = SyncStateKind.SYNCING,
                    isHosting = false,
                    connectedDeviceAddress = address,
                    sentCount = 0,
                    receivedCount = 0,
                    progressFraction = 0.03f,
                    verificationCode = null,
                    errorMessage = null,
                    statusMessage = "جارٍ الاتصال بالجهاز المحدد..."
                )
                transport = client.connect(address, SyncConstants.CONNECT_TIMEOUT_MS)
                activeTransport = transport
                runAuthenticatedSyncSession(
                    transport = transport,
                    role = PeerAuthProtocol.Role.CLIENT
                )
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                reportError(ex.message ?: "فشل الاتصال بالجهاز الآخر")
            } finally {
                cleanupSession(transport)
            }
        }
    }

    override fun confirmSasAndTrust(accepted: Boolean) {
        sasDecisionDeferred?.complete(accepted)
    }

    override fun startSyncNow() {
        val target = lastTargetAddress
            ?: trustedPeersFlow.value.firstOrNull()?.bluetoothAddress
            ?: pairedDevices.value.firstOrNull { it.isTrusted }?.address
            ?: pairedDevices.value.firstOrNull()?.address
        if (target != null) {
            connectToDevice(target)
        } else {
            startHosting()
        }
    }

    override fun disconnect() {
        sasDecisionDeferred?.complete(false)
        sasDecisionDeferred = null
        activeServer?.close()
        activeServer = null
        activeClient?.cancelPendingConnect()
        activeClient = null
        activeTransport?.close()
        activeTransport = null
        activeJob?.cancel()
        activeJob = null
        sessionBusy.set(false)
        refreshBluetoothState()
    }

    override suspend fun removeTrustedPeer(deviceId: String) {
        peerDao.deleteByDeviceId(deviceId)
    }

    override suspend fun clearSyncHistoryAndPeers() {
        disconnect()
        peerDao.deleteAll()
        syncLogDao.deleteAll()
    }

    private suspend fun runAuthenticatedSyncSession(
        transport: RfcommTransport,
        role: PeerAuthProtocol.Role
    ) {
        val localDisplayName = preferencesDataStore.settingsFlow.first().deviceDisplayName
            .ifBlank { bluetoothController.getLocalDeviceName() }

        _connectionState.value = BluetoothConnectionState.AUTHENTICATING
        _syncProgress.value = _syncProgress.value.copy(
            state = SyncStateKind.SYNCING,
            connectedDeviceAddress = transport.remoteAddress,
            connectedDeviceName = TextSanitizer.sanitizeDeviceName(transport.remoteName),
            progressFraction = 0.05f,
            statusMessage = "جارٍ المصادقة الأمنية وإنشاء قناة مشفرة..."
        )

        val authOutcome = withTimeout(SyncConstants.HANDSHAKE_TIMEOUT_MS + SyncConstants.SAS_CONFIRM_TIMEOUT_MS) {
            authProtocol.performHandshake(
                inputStream = transport.inputStream,
                outputStream = transport.outputStream,
                role = role,
                localDeviceName = localDisplayName,
                isPeerAlreadyTrusted = { fingerprintHex, deviceId ->
                    val existing = peerDao.getByFingerprint(fingerprintHex)
                    existing != null && existing.deviceId == deviceId
                },
                awaitUserSasConfirmation = { peerName, fingerprintShort, sasCode ->
                    val deferred = CompletableDeferred<Boolean>()
                    sasDecisionDeferred = deferred
                    _connectionState.value = BluetoothConnectionState.AWAITING_SAS_CONFIRM
                    _syncProgress.value = _syncProgress.value.copy(
                        state = SyncStateKind.AWAITING_VERIFICATION,
                        connectedDeviceName = peerName,
                        peerFingerprintShort = fingerprintShort,
                        verificationCode = PairingCodeFormatter.formatForDisplay(sasCode),
                        statusMessage = "تحقق من تطابق رمز الأمان على الجهازين"
                    )
                    val decision = withTimeoutOrNull(SyncConstants.SAS_CONFIRM_TIMEOUT_MS) {
                        deferred.await()
                    } ?: false
                    sasDecisionDeferred = null
                    decision
                }
            )
        }

        when (authOutcome) {
            is PeerAuthProtocol.AuthOutcome.Rejected -> {
                syncLogDao.insert(
                    SyncLogEntity(
                        timestamp = timeProvider.nowMillis(),
                        peerFingerprintShort = "rejected",
                        sentCount = 0,
                        receivedCount = 0,
                        conflictsResolved = 0,
                        success = false,
                        errorCode = authOutcome.errorCode
                    )
                )
                reportError(authOutcome.reasonAr)
                return
            }

            is PeerAuthProtocol.AuthOutcome.Authenticated -> {
                val peer = authOutcome.peer
                val now = timeProvider.nowMillis()
                val shortFp = peer.fingerprintHex.take(12).chunked(4).joinToString(" ")

                // Enforce two-person limit cleanly for new peers
                if (authOutcome.wasNewlyTrusted) {
                    val existingPeers = peerDao.getTrustedPeers()
                    if (existingPeers.size >= SecurityConstants.MAX_TRUSTED_PEERS &&
                        existingPeers.none { it.deviceId == peer.deviceId }
                    ) {
                        authOutcome.session.close()
                        reportError("التطبيق مخصص لشخصين فقط. احذف جهازًا موثوقًا من الإعدادات لإضافة جهاز جديد.")
                        return
                    }
                    peerDao.upsert(
                        TrustedPeerEntity(
                            deviceId = peer.deviceId,
                            displayName = peer.deviceName,
                            bluetoothAddress = transport.remoteAddress,
                            publicKeyBase64 = peer.identityPublicKeyBase64,
                            fingerprintHex = peer.fingerprintHex,
                            trustedAt = now,
                            lastSeenAt = now
                        )
                    )
                } else {
                    peerDao.touchPeer(peer.deviceId, transport.remoteAddress, peer.deviceName, now)
                }

                lastTargetAddress = transport.remoteAddress
                _connectionState.value = BluetoothConnectionState.CONNECTED
                _syncProgress.value = _syncProgress.value.copy(
                    state = SyncStateKind.SYNCING,
                    connectedDeviceName = peer.deviceName,
                    peerFingerprintShort = shortFp,
                    verificationCode = null,
                    errorMessage = null,
                    statusMessage = "اتصال مشفر مؤكد — بدء المزامنة..."
                )

                val localDeviceId = identityManager.getLocalIdentity().deviceId
                authOutcome.session.use { secureChannel ->
                    val stats = syncEngine.runBidirectionalSync(
                        channel = secureChannel,
                        role = role,
                        localDeviceId = localDeviceId,
                        onProgress = { progress ->
                            _syncProgress.value = _syncProgress.value.copy(
                                state = SyncStateKind.SYNCING,
                                progressFraction = progress.fraction,
                                sentCount = progress.sentCount,
                                receivedCount = progress.receivedCount,
                                statusMessage = progress.messageAr
                            )
                        }
                    )

                    val finishedAt = timeProvider.nowMillis()
                    preferencesDataStore.setLastSyncTime(finishedAt)
                    syncLogDao.insert(
                        SyncLogEntity(
                            timestamp = finishedAt,
                            peerFingerprintShort = shortFp,
                            sentCount = stats.sentCount,
                            receivedCount = stats.receivedCount,
                            conflictsResolved = stats.conflictsResolvedCount,
                            success = true,
                            errorCode = null
                        )
                    )
                    syncLogDao.pruneOldLogs()

                    _syncProgress.value = SyncProgress(
                        state = SyncStateKind.COMPLETED,
                        connectedDeviceName = peer.deviceName,
                        connectedDeviceAddress = transport.remoteAddress,
                        peerFingerprintShort = shortFp,
                        verificationCode = null,
                        sentCount = stats.sentCount,
                        receivedCount = stats.receivedCount,
                        mergedCount = stats.mergedAppliedCount,
                        conflictsResolvedCount = stats.conflictsResolvedCount,
                        deletedAppliedCount = stats.deletedAppliedCount,
                        progressFraction = 1f,
                        statusMessage = "اكتملت المزامنة بنجاح",
                        errorMessage = null,
                        lastSyncTimeMillis = finishedAt,
                        isHosting = false
                    )
                }
            }
        }
    }

    private fun ensureReadyOrReportError(): Boolean {
        bluetoothController.refreshState()
        if (!bluetoothController.isSupported.value) {
            reportError("هذا الجهاز لا يدعم البلوتوث")
            return false
        }
        if (!bluetoothController.hasPermissions.value) {
            _connectionState.value = BluetoothConnectionState.PERMISSION_REQUIRED
            reportError("يرجى منح صلاحيات البلوتوث أولاً")
            return false
        }
        if (!bluetoothController.isEnabled.value) {
            _connectionState.value = BluetoothConnectionState.DISABLED
            reportError("البلوتوث متوقف — يرجى تفعيله من النظام")
            return false
        }
        return true
    }

    private fun reportError(messageAr: String) {
        SafeLogger.w("SYNC", "Sync error reported", "SYNC_FAIL")
        _connectionState.value = BluetoothConnectionState.ERROR
        _syncProgress.value = _syncProgress.value.copy(
            state = SyncStateKind.ERROR,
            isHosting = false,
            verificationCode = null,
            progressFraction = null,
            statusMessage = "تعذرت إتمام المزامنة",
            errorMessage = messageAr
        )
    }

    private fun cleanupSession(transport: RfcommTransport?) {
        sasDecisionDeferred?.complete(false)
        sasDecisionDeferred = null
        activeServer?.close()
        activeServer = null
        activeClient = null
        runCatching { transport?.close() }
        activeTransport = null
        sessionBusy.set(false)
        if (_connectionState.value == BluetoothConnectionState.CONNECTED ||
            _connectionState.value == BluetoothConnectionState.LISTENING
        ) {
            _connectionState.value = BluetoothConnectionState.DISCONNECTED
        }
    }
}
