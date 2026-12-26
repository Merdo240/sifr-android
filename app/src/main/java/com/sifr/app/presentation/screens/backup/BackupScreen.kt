package com.sifr.app.presentation.screens.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.core.utils.DateFormatter
import com.sifr.app.presentation.components.SifrConfirmDialog
import com.sifr.app.presentation.components.SifrIcons
import com.sifr.app.presentation.components.SifrPrimaryButton
import com.sifr.app.presentation.components.SifrSecondaryButton
import com.sifr.app.presentation.components.SifrTextField
import com.sifr.app.presentation.components.SifrTopBar
import com.sifr.app.presentation.theme.SifrThemeTokens

@Composable
fun BackupScreen(
    onBackClick: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = SifrThemeTokens.colors

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(AppConstants.BACKUP_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            viewModel.performExport(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onImportFileSelected(uri)
        }
    }

    Scaffold(
        containerColor = colors.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding)
                .imePadding()
        ) {
            SifrTopBar(
                title = "النسخ الاحتياطي",
                subtitle = "نسخ مشفرة بـ AES-256-GCM عبر SAF",
                onBackClick = onBackClick
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Status / Feedback Banners
                if (!state.statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.elevatedSurface,
                        border = BorderStroke(1.dp, colors.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accent,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Metadata Summary Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "آخر نسخة احتياطية",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        InfoRow(
                            label = "التاريخ",
                            value = DateFormatter.formatDateTime(state.backupMetadata.lastBackupAtMillis)
                        )
                        InfoRow(
                            label = "الحجم",
                            value = DateFormatter.formatFileSize(state.backupMetadata.lastBackupSizeBytes)
                        )
                        InfoRow(
                            label = "السجلات المحلية الحالية",
                            value = "${state.activeRecordCount}"
                        )
                        if (!state.backupMetadata.lastBackupChecksumShort.isNullOrBlank()) {
                            InfoRow(
                                label = "بصمة التحقق",
                                value = state.backupMetadata.lastBackupChecksumShort.orEmpty()
                            )
                        }
                    }
                }

                // Export Encrypted Backup Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "إنشاء وتصدير نسخة مشفرة",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText
                        )
                        Text(
                            text = "لا تُخزّن كلمة المرور داخل التطبيق أو الملف. احتفظ بها في مكان آمن لأنها مطلوبة للاستعادة لاحقًا.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )

                        SifrTextField(
                            value = state.exportPassphrase,
                            onValueChange = viewModel::onExportPassphraseChange,
                            label = "كلمة مرور التشفير",
                            placeholder = "${SecurityConstants.MIN_PASSPHRASE_LENGTH} أحرف على الأقل",
                            singleLine = true,
                            visualTransformation = if (state.showExportPassphrase) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingContent = {
                                IconButton(onClick = viewModel::toggleExportPassphraseVisibility) {
                                    Icon(
                                        imageVector = if (state.showExportPassphrase) {
                                            SifrIcons.EyeOff
                                        } else {
                                            SifrIcons.Eye
                                        },
                                        contentDescription = "إظهار أو إخفاء كلمة المرور",
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )

                        SifrTextField(
                            value = state.exportConfirmPassphrase,
                            onValueChange = viewModel::onExportConfirmPassphraseChange,
                            label = "تأكيد كلمة المرور",
                            placeholder = "أعد إدخال كلمة المرور",
                            singleLine = true,
                            visualTransformation = if (state.showExportPassphrase) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )

                        SifrPrimaryButton(
                            text = if (state.isBusy) "جارٍ التجهيز..." else "تصدير ملف نسخة احتياطية",
                            icon = SifrIcons.Download,
                            enabled = !state.isBusy,
                            onClick = {
                                if (viewModel.validateExportPassphrase()) {
                                    exportLauncher.launch(viewModel.suggestedExportFileName())
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Import & Restore Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "استيراد واستعادة نسخة",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText
                        )
                        Text(
                            text = "يتم التحقق من سلامة الملف والتشفير والبنية قبل عرض خيار التأكيد. تُدمج السجلات بأمان دون مسح بياناتك الحالية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )

                        SifrTextField(
                            value = state.importPassphrase,
                            onValueChange = viewModel::onImportPassphraseChange,
                            label = "كلمة مرور الملف",
                            placeholder = "أدخل كلمة مرور النسخة",
                            singleLine = true,
                            visualTransformation = if (state.showImportPassphrase) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingContent = {
                                IconButton(onClick = viewModel::toggleImportPassphraseVisibility) {
                                    Icon(
                                        imageVector = if (state.showImportPassphrase) {
                                            SifrIcons.EyeOff
                                        } else {
                                            SifrIcons.Eye
                                        },
                                        contentDescription = "إظهار أو إخفاء كلمة المرور",
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )

                        SifrSecondaryButton(
                            text = "اختيار ملف .sifr للاستيراد",
                            icon = SifrIcons.Upload,
                            enabled = !state.isBusy,
                            onClick = {
                                if (viewModel.validateImportPassphrase()) {
                                    importLauncher.launch(arrayOf("*/*"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (state.isBusy) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    val preview = state.importPreview
    if (preview != null) {
        SifrConfirmDialog(
            title = "تأكيد استعادة النسخة",
            message = buildString {
                append("تم التحقق من سلامة الملف بنجاح.\n")
                append("تاريخ النسخة: ${DateFormatter.formatDateTime(preview.createdAt)}\n")
                append("السجلات النشطة: ${preview.activeCount} · المحذوفة (تومبستون): ${preview.deletedCount}\n")
                append("الحجم: ${DateFormatter.formatFileSize(preview.fileSizeBytes)}\n")
                append("بصمة المحتوى: ${preview.sha256Short}\n\n")
                append("هل تريد دمج هذه السجلات بأمان مع قائمتك الحالية؟")
            },
            confirmText = "استعادة ودمج",
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::dismissImportPreview
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = SifrThemeTokens.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.primaryText
            )
        }
        HorizontalDivider(color = colors.divider.copy(alpha = 0.6f))
    }
}
