package com.sifr.app.presentation.screens.synchronization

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sifr.app.core.utils.DateFormatter
import com.sifr.app.domain.models.SyncStateKind
import com.sifr.app.presentation.components.SifrPrimaryButton
import com.sifr.app.presentation.components.SifrSecondaryButton
import com.sifr.app.presentation.components.SifrSectionHeader
import com.sifr.app.presentation.components.SifrStatusBadge
import com.sifr.app.presentation.components.SifrTopBar
import com.sifr.app.presentation.components.SifrIcons
import com.sifr.app.presentation.screens.pairing.SasVerificationDialog
import com.sifr.app.presentation.theme.SifrThemeTokens
import kotlin.math.roundToInt

@Composable
fun SyncScreen(
    onBackClick: () -> Unit,
    onNavigateToPairing: () -> Unit,
    viewModel: SyncViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val progress = state.syncProgress
    val colors = SifrThemeTokens.colors

    LaunchedEffect(Unit) {
        viewModel.refreshState()
    }

    val isBusy = progress.state == SyncStateKind.SYNCING ||
        progress.state == SyncStateKind.AWAITING_VERIFICATION ||
        progress.isHosting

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
                title = "المزامنة",
                subtitle = "تبادل ثنائي الاتجاه عبر البلوتوث المشفر",
                onBackClick = onBackClick
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Main Sync Progress Card
                item(key = "sync_main") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SifrStatusBadge(
                                    text = progress.state.labelAr,
                                    dotColor = if (progress.state == SyncStateKind.ERROR) {
                                        colors.error
                                    } else {
                                        colors.accent
                                    }
                                )
                                Text(
                                    text = state.connectionState.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.secondaryText
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = progress.connectedDeviceName ?: "لا يوجد جهاز متصل حاليًا",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = progress.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (progress.state == SyncStateKind.ERROR) {
                                        colors.error
                                    } else {
                                        colors.secondaryText
                                    }
                                )
                            }

                            if (progress.state == SyncStateKind.SYNCING || progress.isHosting) {
                                val fraction = progress.progressFraction
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (fraction != null) {
                                        LinearProgressIndicator(
                                            progress = { fraction.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = colors.accent,
                                            trackColor = colors.elevatedSurface
                                        )
                                        Text(
                                            text = "${(fraction * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accent
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = colors.accent,
                                            trackColor = colors.elevatedSurface
                                        )
                                    }
                                }
                            }

                            if (progress.state == SyncStateKind.ERROR && !progress.errorMessage.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.elevatedSurface,
                                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = SifrIcons.AlertCircle,
                                            contentDescription = null,
                                            tint = colors.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = progress.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.error
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.divider)

                            // Sent / Received / Pending Counters
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricTile(
                                    label = "المرسلة",
                                    value = "${progress.sentCount}",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "المستقبلة",
                                    value = "${progress.receivedCount}",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "تعارضات حُلّت",
                                    value = "${progress.conflictsResolvedCount}",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "آخر مزامنة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                                Text(
                                    text = DateFormatter.formatDateTime(progress.lastSyncTimeMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.primaryText
                                )
                            }

                            if (isBusy) {
                                SifrSecondaryButton(
                                    text = "إيقاف / قطع الاتصال",
                                    onClick = viewModel::disconnect,
                                    contentColor = colors.error,
                                    borderColor = colors.error.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SifrPrimaryButton(
                                            text = "بدء المزامنة",
                                            icon = SifrIcons.Sync,
                                            onClick = viewModel::startSyncNow,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                        SifrSecondaryButton(
                                            text = "استقبال",
                                            icon = SifrIcons.Radio,
                                            onClick = viewModel::startHosting,
                                            modifier = Modifier.weight(0.9f)
                                        )
                                    }
                                    SifrSecondaryButton(
                                        text = "اختيار جهاز / إعداد الاقتران",
                                        icon = SifrIcons.Bluetooth,
                                        onClick = onNavigateToPairing,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Recent Sync History (privacy-safe: counts + fingerprint only)
                item(key = "logs_header") {
                    SifrSectionHeader(title = "سجل المزامنات الأخيرة")
                }

                if (state.recentLogs.isEmpty()) {
                    item(key = "no_logs") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لا توجد عمليات مزامنة مسجلة بعد. سيظهر هنا ملخص كل مزامنة دون تخزين أي أسماء أو بيانات شخصية.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.recentLogs, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (log.success) {
                                            "إرسال ${log.sentCount} · استقبال ${log.receivedCount}"
                                        } else {
                                            "عملية غير مكتملة (${log.errorCode ?: "ERROR"})"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (log.success) colors.primaryText else colors.error
                                    )
                                    Text(
                                        text = DateFormatter.formatDateTime(log.timestamp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText
                                    )
                                }
                                Text(
                                    text = if (log.conflictsResolved > 0) {
                                        "${log.conflictsResolved} تعارض"
                                    } else {
                                        log.peerFingerprintShort
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val sasCode = progress.verificationCode
    if (progress.state == SyncStateKind.AWAITING_VERIFICATION && sasCode != null) {
        SasVerificationDialog(
            peerName = progress.connectedDeviceName ?: "جهاز الشريك",
            fingerprintShort = progress.peerFingerprintShort ?: "—",
            sasCode = sasCode,
            onAccept = { viewModel.confirmSas(true) },
            onReject = { viewModel.confirmSas(false) }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = SifrThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.elevatedSurface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
        }
    }
}
