package com.sifr.app.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sifr.app.core.utils.DateFormatter
import com.sifr.app.domain.models.SyncProgress
import com.sifr.app.domain.models.SyncStateKind
import com.sifr.app.presentation.theme.SifrThemeTokens

@Composable
fun SyncStatusCard(
    syncProgress: SyncProgress,
    recordCount: Int,
    pendingCount: Int,
    onSyncClick: () -> Unit,
    onPairingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SifrThemeTokens.colors
    val dotColor = when (syncProgress.state) {
        SyncStateKind.COMPLETED, SyncStateKind.READY, SyncStateKind.PAIRED -> colors.accent
        SyncStateKind.SYNCING, SyncStateKind.AWAITING_VERIFICATION -> colors.accent
        SyncStateKind.ERROR -> colors.error
        SyncStateKind.UNPAIRED -> colors.secondaryText
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SifrStatusBadge(
                    text = syncProgress.state.labelAr,
                    dotColor = dotColor,
                    textColor = if (syncProgress.state == SyncStateKind.ERROR) {
                        colors.error
                    } else {
                        colors.primaryText
                    }
                )
                Text(
                    text = DateFormatter.formatRelativeOrDate(syncProgress.lastSyncTimeMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "$recordCount",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = when {
                            recordCount == 0 -> "لا توجد سجلات بعد"
                            pendingCount > 0 -> "سجل · $pendingCount بانتظار المزامنة"
                            else -> "سجل محفوظ محليًا"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SifrIconActionButton(
                        icon = SifrIcons.Bluetooth,
                        contentDescription = "إعداد الاقتران",
                        onClick = onPairingClick,
                        containerColor = colors.elevatedSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.accent,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onSyncClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = SifrIcons.Sync,
                                contentDescription = null,
                                tint = colors.onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "مزامنة",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onAccent
                            )
                        }
                    }
                }
            }

            if (syncProgress.state == SyncStateKind.SYNCING) {
                Spacer(modifier = Modifier.height(12.dp))
                val progress = syncProgress.progressFraction
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colors.accent,
                        trackColor = colors.elevatedSurface
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colors.accent,
                        trackColor = colors.elevatedSurface
                    )
                }
            }

            if (syncProgress.state == SyncStateKind.ERROR && !syncProgress.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.divider)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = SifrIcons.AlertCircle,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = syncProgress.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error
                    )
                }
            }
        }
    }
}
