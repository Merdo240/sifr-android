package com.sifr.app.presentation.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sifr.app.BuildConfig
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.domain.models.ThemeMode
import com.sifr.app.presentation.components.SifrConfirmDialog
import com.sifr.app.presentation.components.SifrIcons
import com.sifr.app.presentation.components.SifrSectionHeader
import com.sifr.app.presentation.components.SifrTopBar
import com.sifr.app.presentation.theme.SifrThemeTokens

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onNavigateToPairing: () -> Unit,
    onNavigateToBackup: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = SifrThemeTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        val message = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearFeedback()
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding)
        ) {
            SifrTopBar(
                title = "الإعدادات",
                subtitle = "${AppConstants.APP_NAME_LATIN} — ${AppConstants.APP_NAME_AR}",
                onBackClick = onBackClick
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Appearance / Theme Switcher
                SifrSectionHeader(title = "المظهر")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionTile(
                            label = "الداكن",
                            icon = SifrIcons.Moon,
                            selected = state.settings.themeMode == ThemeMode.DARK,
                            onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOptionTile(
                            label = "النهاري",
                            icon = SifrIcons.Sun,
                            selected = state.settings.themeMode == ThemeMode.LIGHT,
                            onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOptionTile(
                            label = "النظام",
                            icon = SifrIcons.Smartphone,
                            selected = state.settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Connections & Data Shortcuts
                SifrSectionHeader(title = "الاتصال والبيانات")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsActionRow(
                            icon = SifrIcons.Bluetooth,
                            title = "إعدادات البلوتوث والاقتران",
                            subtitle = "بصمة جهازك: ${state.localFingerprintShort}",
                            onClick = onNavigateToPairing
                        )
                        HorizontalDivider(color = colors.divider)
                        SettingsActionRow(
                            icon = SifrIcons.Archive,
                            title = "إدارة النسخ الاحتياطية",
                            subtitle = "تصدير واستيراد مشفر عبر SAF",
                            onClick = onNavigateToBackup
                        )
                    }
                }

                // Trusted Peers
                if (state.trustedPeers.isNotEmpty()) {
                    SifrSectionHeader(title = "الأجهزة الموثوقة (${state.trustedPeers.size}/2)")
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            state.trustedPeers.forEachIndexed { index, peer ->
                                if (index > 0) HorizontalDivider(color = colors.divider)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = peer.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = peer.fingerprintShort,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.elevatedSurface,
                                        modifier = Modifier.clickable {
                                            viewModel.removeTrustedPeer(peer.deviceId)
                                        }
                                    ) {
                                        Text(
                                            text = "إزالة",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.error,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Security Notes on Bluetooth Classic
                SifrSectionHeader(title = "ملاحظة أمنية")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.elevatedSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = SifrIcons.ShieldCheck,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "يعمل التطبيق محليًا بالكامل دون خوادم أو إنترنت. نظرًا لمحدوديات أمان Bluetooth Classic التقليدي، يضيف صِفر طبقة مصادقة وتشفير مستقلة (ECDH P-256 + ECDSA + رمز تحقق SAS + AES-256-GCM) لمنع الاعتراض أو العبث.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                // Danger Zone
                SifrSectionHeader(title = "إدارة البيانات المحلية")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showClearDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = SifrIcons.Trash,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مسح جميع بيانات التطبيق",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.error
                            )
                            Text(
                                text = "يحذف جميع السجلات والأجهزة الموثوقة محليًا",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }

                // Version Info
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = SifrIcons.Info,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "إصدار التطبيق",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.primaryText
                            )
                        }
                        Text(
                            text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.secondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showClearDialog) {
        SifrConfirmDialog(
            title = "مسح جميع البيانات",
            message = "هل أنت متأكد من حذف جميع السجلات والأجهزة الموثوقة وسجل المزامنة على هذا الجهاز؟ لا يمكن التراجع عن هذه العملية ما لم تكن لديك نسخة احتياطية.",
            confirmText = "مسح نهائي",
            isDestructive = true,
            onConfirm = {
                showClearDialog = false
                viewModel.clearAllData()
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SifrThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.accent else colors.elevatedSurface,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.onAccent else colors.primaryText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.onAccent else colors.primaryText
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = SifrThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
        }
        Icon(
            imageVector = SifrIcons.ChevronLeft,
            contentDescription = null,
            tint = colors.secondaryText,
            modifier = Modifier.size(18.dp)
        )
    }
}
