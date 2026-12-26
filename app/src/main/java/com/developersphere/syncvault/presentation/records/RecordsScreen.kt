package com.developersphere.syncvault.presentation.records

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.RecordSummary
import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.presentation.records.components.RecordListItem
import com.developersphere.syncvault.presentation.records.components.SwipeToDeleteContainer
import com.developersphere.syncvault.presentation.records.components.SyncStatusBanner
import com.developersphere.syncvault.ui.theme.SyncVaultTheme

@Composable
fun RecordsRoute(
    onAddRecord: () -> Unit,
    onOpenRecord: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: RecordsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    RecordsScreen(
        uiState = uiState,
        onAddRecord = onAddRecord,
        onOpenRecord = onOpenRecord,
        onOpenSettings = onOpenSettings,
        onSyncNow = viewModel::onSyncNow,
        onDeleteRecord = viewModel::onDeleteRecord,
        onRetry = viewModel::onRetry,
        onMessageShown = viewModel::onMessageShown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    uiState: RecordsUiState,
    onAddRecord: () -> Unit,
    onOpenRecord: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSyncNow: () -> Unit,
    onDeleteRecord: (String) -> Unit,
    onRetry: () -> Unit,
    onMessageShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = uiState.messageRes?.let { stringResource(it) }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.records_title)) },
                actions = {
                    IconButton(onClick = onSyncNow, enabled = !uiState.syncState.isSyncing) {
                        Icon(Icons.Outlined.Sync, stringResource(R.string.action_sync_now))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, stringResource(R.string.action_sync_settings))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRecord,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_add_record)) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SyncStatusBanner(syncState = uiState.syncState)

            when (val listState = uiState.listState) {
                RecordListState.Loading -> LoadingContent()
                RecordListState.Empty -> EmptyContent()
                RecordListState.Error -> ErrorContent(onRetry = onRetry)
                is RecordListState.Content -> RecordList(
                    records = listState.records,
                    onOpenRecord = onOpenRecord,
                    onDeleteRecord = onDeleteRecord
                )
            }
        }
    }
}

@Composable
private fun RecordList(
    records: List<RecordSummary>,
    onOpenRecord: (String) -> Unit,
    onDeleteRecord: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = dimensionResource(R.dimen.spacing_medium),
            end = dimensionResource(R.dimen.spacing_medium),
            top = dimensionResource(R.dimen.spacing_medium),
            bottom = dimensionResource(R.dimen.list_bottom_padding)
        ),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items = records, key = { it.id }) { record ->
            SwipeToDeleteContainer(
                onDelete = { onDeleteRecord(record.id) },
                modifier = Modifier.animateItem()
            ) {
                RecordListItem(
                    record = record,
                    onClick = { onOpenRecord(record.id) },
                    onDelete = { onDeleteRecord(record.id) }
                )
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    val description = stringResource(R.string.records_loading)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}

@Composable
private fun EmptyContent() {
    CenteredMessage(
        title = stringResource(R.string.records_empty_title),
        message = stringResource(R.string.records_empty_message)
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(dimensionResource(R.dimen.empty_icon_size))
        )
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    CenteredMessage(
        title = stringResource(R.string.records_error),
        message = null,
        action = {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(dimensionResource(R.dimen.empty_icon_size))
        )
    }
}

@Composable
private fun CenteredMessage(
    title: String,
    message: String?,
    action: @Composable () -> Unit = {},
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.spacing_small),
            Alignment.CenterVertically
        ),
        modifier = Modifier
            .fillMaxSize()
            .padding(dimensionResource(R.dimen.spacing_xl))
    ) {
        icon()
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        action()
    }
}

@Preview(showBackground = true)
@Composable
private fun RecordsScreenPreview() {
    SyncVaultTheme {
        RecordsScreen(
            uiState = RecordsUiState(
                listState = RecordListState.Content(
                    listOf(
                        RecordSummary("1", "Bank locker pin", "finance", 0L, SyncStatus.SYNCED),
                        RecordSummary("2", "Wifi password", "home", 0L, SyncStatus.PENDING),
                        RecordSummary("3", "Passport number", "", 0L, SyncStatus.FAILED)
                    )
                ),
                syncState = SyncState(lastSyncedAt = 0L)
            ),
            onAddRecord = {},
            onOpenRecord = {},
            onOpenSettings = {},
            onSyncNow = {},
            onDeleteRecord = {},
            onRetry = {},
            onMessageShown = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecordsEmptyPreview() {
    SyncVaultTheme {
        RecordsScreen(
            uiState = RecordsUiState(listState = RecordListState.Empty),
            onAddRecord = {},
            onOpenRecord = {},
            onOpenSettings = {},
            onSyncNow = {},
            onDeleteRecord = {},
            onRetry = {},
            onMessageShown = {}
        )
    }
}
