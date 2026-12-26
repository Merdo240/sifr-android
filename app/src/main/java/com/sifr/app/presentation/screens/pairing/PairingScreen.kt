package com.sifr.app.presentation.screens.pairing

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sifr.app.bluetooth.connection.BluetoothPermissionHelper
import com.sifr.app.domain.models.BluetoothConnectionState
import com.sifr.app.domain.models.BluetoothPeerDevice
import com.sifr.app.domain.models.SyncStateKind
import com.sifr.app.presentation.components.SifrPrimaryButton
import com.sifr.app.presentation.components.SifrSecondaryButton
import com.sifr.app.presentation.components.SifrSectionHeader
import com.sifr.app.presentation.components.SifrStatusBadge
import com.sifr.app.presentation.components.SifrTopBar
import com.sifr.app.presentation.components.SifrIcons
import com.sifr.app.presentation.theme.SifrThemeTokens

@Composable
fun PairingScreen(
    onBackClick: () -> Unit,
    onNavigateToSync: () -> Unit,
    viewModel: PairingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = SifrThemeTokens.colors

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshState()
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshState()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshState()
    }

    Scaffold(
        containerColor = colors.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding)
        ) {
            SifrTopBar(
                title = "الاقتران عبر البلوتوث",
                subtitle = "اتصال مباشر ومشفر بين جهازين فقط",
                onBackClick = onBackClick
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Bluetooth Status Card
                item(key = "bt_status") {
                    val dotColor = when (state.connectionState) {
                        BluetoothConnectionState.CONNECTED -> colors.accent
                        BluetoothConnectionState.LISTENING,
                        BluetoothConnectionState.CONNECTING,
                        BluetoothConnectionState.AUTHENTICATING,
                        BluetoothConnectionState.AWAITING_SAS_CONFIRM -> colors.accent
                        BluetoothConnectionState.ERROR,
                        BluetoothConnectionState.UNSUPPORTED -> colors.error
                        else -> colors.secondaryText
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SifrStatusBadge(
                                    text = state.connectionState.labelAr,
                                    dotColor = dotColor
                                )
                                Text(
                                    text = "بصمتك: ${state.localFingerprintShort}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }

                            Text(
                                text = state.syncProgress.statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.primaryText
                            )

                            when {
                                !state.hasPermissions -> {
                                    SifrPrimaryButton(
                                        text = "منح صلاحيات البلوتوث",
                                        icon = SifrIcons.ShieldCheck,
                                        onClick = {
                                            permissionLauncher.launch(
                                                BluetoothPermissionHelper.requiredPermissions()
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                !state.isBluetoothEnabled -> {
                                    SifrPrimaryButton(
                                        text = "تفعيل البلوتوث",
                                        icon = SifrIcons.Bluetooth,
                                        onClick = {
                                            enableBluetoothLauncher.launch(
                                                Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                state.connectionState == BluetoothConnectionState.LISTENING ||
                                    state.connectionState == BluetoothConnectionState.CONNECTING ||
                                    state.connectionState == BluetoothConnectionState.AUTHENTICATING ||
                                    state.connectionState == BluetoothConnectionState.CONNECTED -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SifrSecondaryButton(
                                            text = "قطع الاتصال",
                                            onClick = viewModel::disconnect,
                                            contentColor = colors.error,
                                            borderColor = colors.error.copy(alpha = 0.5f),
                                            modifier = Modifier.weight(1f)
                                        )
                                        SifrPrimaryButton(
                                            text = "شاشة المزامنة",
                                            icon = SifrIcons.Sync,
                                            onClick = onNavigateToSync,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                else -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SifrPrimaryButton(
                                            text = "استقبال اتصال",
                                            icon = SifrIcons.Radio,
                                            onClick = {
                                                viewModel.startHosting()
                                                onNavigateToSync()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        SifrSecondaryButton(
                                            text = if (state.isScanning) "إيقاف البحث" else "بحث عن أجهزة",
                                            icon = SifrIcons.Search,
                                            onClick = {
                                                if (state.isScanning) viewModel.stopDiscovery()
                                                else viewModel.startDiscovery()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Security Notice
                item(key = "sec_info") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = SifrIcons.Lock,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "الاقتران الأول يتطلب تأكيد رمز الأمان المكوّن من 6 أرقام على الجهازين معًا، ثم تُشفَّر جميع السجلات عبر ECDH وAES-256-GCM.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }

                // Paired Devices Section
                item(key = "paired_header") {
                    SifrSectionHeader(
                        title = "الأجهزة المقترنة بالنظام (${state.pairedDevices.size})"
                    )
                }

                if (state.pairedDevices.isEmpty()) {
                    item(key = "no_paired") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (!state.isBluetoothEnabled) {
                                    "فعّل البلوتوث لعرض الأجهزة المقترنة."
                                } else {
                                    "لا توجد أجهزة مقترنة حاليًا. اقترن بجهاز الشريك من إعدادات البلوتوث في الهاتف أو استخدم البحث أدناه."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.pairedDevices, key = { "bonded_${it.address}" }) { device ->
                        PeerDeviceCard(
                            device = device,
                            onConnectClick = {
                                viewModel.connectToDevice(device.address)
                                onNavigateToSync()
                            },
                            onDisconnectClick = viewModel::disconnect
                        )
                    }
                }

                // Discovered Devices Section
                if (state.isScanning || state.discoveredDevices.isNotEmpty()) {
                    item(key = "discovered_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SifrSectionHeader(
                                title = "الأجهزة القريبة (${state.discoveredDevices.size})",
                                modifier = Modifier.weight(1f)
                            )
                            if (state.isScanning) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    items(state.discoveredDevices, key = { "disc_${it.address}" }) { device ->
                        PeerDeviceCard(
                            device = device,
                            onConnectClick = {
                                viewModel.stopDiscovery()
                                viewModel.connectToDevice(device.address)
                                onNavigateToSync()
                            },
                            onDisconnectClick = viewModel::disconnect
                        )
                    }
                }
            }
        }
    }

    // SAS Verification Dialog (if user stays on pairing screen during handshake)
    val sasCode = state.syncProgress.verificationCode
    if (state.syncProgress.state == SyncStateKind.AWAITING_VERIFICATION && sasCode != null) {
        SasVerificationDialog(
            peerName = state.syncProgress.connectedDeviceName ?: "جهاز الشريك",
            fingerprintShort = state.syncProgress.peerFingerprintShort ?: "—",
            sasCode = sasCode,
            onAccept = { viewModel.confirmSas(true) },
            onReject = { viewModel.confirmSas(false) }
        )
    }
}

@Composable
private fun PeerDeviceCard(
    device: BluetoothPeerDevice,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    val colors = SifrThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            if (device.isConnected) colors.accent else colors.divider
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            device.isConnected -> "متصل الآن"
                            device.isTrusted -> "موثوق ومقترن"
                            device.isBonded -> "مقترن بالنظام"
                            else -> "متاح للاتصال"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (device.isTrusted || device.isConnected) colors.accent else colors.secondaryText
                    )
                    if (!device.fingerprintShort.isNullOrBlank()) {
                        Text(
                            text = "· ${device.fingerprintShort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            if (device.isConnected) {
                SifrSecondaryButton(
                    text = "قطع",
                    onClick = onDisconnectClick,
                    contentColor = colors.error,
                    borderColor = colors.error.copy(alpha = 0.5f)
                )
            } else {
                SifrPrimaryButton(
                    text = "اتصال",
                    onClick = onConnectClick
                )
            }
        }
    }
}

@Composable
fun SasVerificationDialog(
    peerName: String,
    fingerprintShort: String,
    sasCode: String,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val colors = SifrThemeTokens.colors
    Dialog(onDismissRequest = onReject) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = SifrIcons.ShieldCheck,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "التحقق من هوية الجهاز",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primaryText
                )
                Text(
                    text = "تأكد أن الرقم التالي يظهر مطابقًا تمامًا على شاشة «$peerName» قبل الموافقة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.elevatedSurface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = sasCode,
                            style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                            color = colors.accent
                        )
                        Text(
                            text = "البصمة: $fingerprintShort",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SifrSecondaryButton(
                        text = "رفض",
                        onClick = onReject,
                        contentColor = colors.error,
                        borderColor = colors.error.copy(alpha = 0.5f),
                        modifier = Modifier.weight(1f)
                    )
                    SifrPrimaryButton(
                        text = "متطابق وموافق",
                        onClick = onAccept,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}
