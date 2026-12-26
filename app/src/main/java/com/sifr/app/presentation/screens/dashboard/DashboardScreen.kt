package com.sifr.app.presentation.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.domain.models.RecordFilterOption
import com.sifr.app.domain.models.RecordSortOption
import com.sifr.app.presentation.components.RecordCard
import com.sifr.app.presentation.components.SifrConfirmDialog
import com.sifr.app.presentation.components.SifrEmptyState
import com.sifr.app.presentation.components.SifrIconActionButton
import com.sifr.app.presentation.components.SifrIcons
import com.sifr.app.presentation.components.SifrSectionHeader
import com.sifr.app.presentation.components.SyncStatusCard
import com.sifr.app.presentation.theme.SifrThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onAddRecordClick: () -> Unit,
    onEditRecordClick: (String) -> Unit,
    onPairingClick: () -> Unit,
    onSyncClick: () -> Unit,
    onBackupClick: () -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = SifrThemeTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        val message = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearFeedback()
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddRecordClick,
                containerColor = colors.accent,
                contentColor = colors.onAccent,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = SifrIcons.Plus,
                        contentDescription = "إضافة سجل جديد",
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "إضافة سجل",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Editorial Header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = AppConstants.APP_NAME_AR,
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.primaryText
                        )
                        Text(
                            text = "سجلات محلية خاصة ومشتركة",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SifrIconActionButton(
                            icon = SifrIcons.Archive,
                            contentDescription = "النسخ الاحتياطي",
                            onClick = onBackupClick
                        )
                        SifrIconActionButton(
                            icon = SifrIcons.Settings,
                            contentDescription = "الإعدادات",
                            onClick = onSettingsClick
                        )
                    }
                }
            }

            // Sync Status Card
            item(key = "sync_card") {
                SyncStatusCard(
                    syncProgress = state.syncProgress,
                    recordCount = state.totalActiveCount,
                    pendingCount = state.pendingSyncCount,
                    onSyncClick = onSyncClick,
                    onPairingClick = onPairingClick
                )
            }

            // Search + Filter/Sort Bar
            item(key = "search_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "ابحث باسم الأم أو الشخص...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText.copy(alpha = 0.7f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = SifrIcons.Search,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            AnimatedVisibility(
                                visible = state.searchQuery.isNotEmpty(),
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = SifrIcons.Close,
                                        contentDescription = "مسح البحث",
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.primaryText),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.divider,
                            cursorColor = colors.accent
                        )
                    )

                    val hasCustomFilter = state.filterOption != RecordFilterOption.ALL ||
                        state.sortOption != RecordSortOption.UPDATED_DESC
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasCustomFilter) colors.accent else colors.surface,
                        border = BorderStroke(1.dp, if (hasCustomFilter) colors.accent else colors.divider),
                        modifier = Modifier
                            .size(54.dp)
                            .clickable { showFilterSheet = true }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = SifrIcons.Filter,
                                contentDescription = "الفلترة والترتيب",
                                tint = if (hasCustomFilter) colors.onAccent else colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Section Title
            item(key = "list_header") {
                SifrSectionHeader(
                    title = "القائمة (${state.records.size})",
                    trailing = "${state.filterOption.labelAr} · ${state.sortOption.labelAr}"
                )
            }

            // Records or Empty State
            if (state.records.isEmpty()) {
                item(key = "empty_state") {
                    val isSearching = state.searchQuery.isNotBlank() ||
                        state.filterOption != RecordFilterOption.ALL
                    SifrEmptyState(
                        icon = if (isSearching) SifrIcons.Search else SifrIcons.FileText,
                        title = if (isSearching) "لا توجد نتائج مطابقة" else "قائمتك فارغة حاليًا",
                        description = if (isSearching) {
                            "جرّب تعديل كلمة البحث أو إزالة الفلاتر لعرض جميع السجلات."
                        } else {
                            "ابدأ بإضافة أول سجل محلي. يمكنك لاحقًا مزامنته مباشرة عبر البلوتوث مع الشريك."
                        },
                        actionLabel = if (!isSearching) "إضافة أول سجل" else null,
                        onActionClick = if (!isSearching) onAddRecordClick else null
                    )
                }
            } else {
                items(
                    items = state.records,
                    key = { it.id }
                ) { record ->
                    RecordCard(
                        record = record,
                        isExpanded = state.expandedRecordId == record.id,
                        onToggleExpand = { viewModel.onToggleExpand(record.id) },
                        onEditClick = { onEditRecordClick(record.id) },
                        onDeleteClick = { viewModel.onRequestDelete(record) }
                    )
                }
            }
        }
    }

    // Filter & Sort Bottom Sheet
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.primaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "الفلترة والترتيب",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primaryText
                )
                HorizontalDivider(color = colors.divider)

                Text(
                    text = "عرض",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.secondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecordFilterOption.entries.forEach { option ->
                        val selected = option == state.filterOption
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) colors.accent else colors.elevatedSurface,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.onFilterChange(option) }
                        ) {
                            Text(
                                text = option.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.onAccent else colors.primaryText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الترتيب حسب",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.secondaryText
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RecordSortOption.entries.forEach { option ->
                        val selected = option == state.sortOption
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.elevatedSurface else colors.surface,
                            border = BorderStroke(1.dp, if (selected) colors.accent else colors.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.onSortChange(option)
                                    showFilterSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.labelAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.primaryText
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = SifrIcons.Check,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Delete Confirmation Dialog
    val deleteTarget = state.recordPendingDelete
    if (deleteTarget != null) {
        SifrConfirmDialog(
            title = "حذف السجل",
            message = "سيتم حذف سجل «${deleteTarget.motherName}» وإرسال إشعار الحذف للجهاز الآخر عند المزامنة القادمة.",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = viewModel::onConfirmDelete,
            onDismiss = viewModel::onDismissDelete
        )
    }
}
