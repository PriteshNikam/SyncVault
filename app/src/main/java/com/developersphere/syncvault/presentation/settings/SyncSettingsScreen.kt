package com.developersphere.syncvault.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.sync.SyncScheduler
import com.developersphere.syncvault.presentation.records.components.SyncStatusBanner
import com.developersphere.syncvault.ui.theme.SyncVaultTheme

@Composable
fun SyncSettingsRoute(
    onBack: () -> Unit,
    viewModel: SyncSettingsViewModel = hiltViewModel()
) {
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    SyncSettingsScreen(
        syncState = syncState,
        onPeriodicSyncToggled = viewModel::onPeriodicSyncToggled,
        onSyncNow = viewModel::onSyncNow,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncSettingsScreen(
    syncState: SyncState,
    onPeriodicSyncToggled: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(dimensionResource(R.dimen.spacing_medium))
        ) {
            SectionTitle(R.string.settings_status_title)
            ElevatedCard {
                SyncStatusBanner(syncState = syncState)
            }

            ElevatedCard {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_periodic_title)) },
                    supportingContent = {
                        Text(
                            stringResource(
                                R.string.settings_periodic_summary,
                                SyncScheduler.PERIODIC_INTERVAL_MINUTES.toInt()
                            )
                        )
                    },
                    trailingContent = {
                        // the whole row handles the toggle, so the switch itself stays silent
                        Switch(checked = syncState.periodicSyncEnabled, onCheckedChange = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.toggleable(
                        value = syncState.periodicSyncEnabled,
                        role = Role.Switch,
                        onValueChange = onPeriodicSyncToggled
                    )
                )
                HorizontalDivider()
                Column(
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
                    modifier = Modifier.padding(dimensionResource(R.dimen.spacing_medium))
                ) {
                    Text(
                        text = stringResource(R.string.settings_constraints_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ConstraintRow(Icons.Outlined.Wifi, R.string.settings_constraint_unmetered)
                    ConstraintRow(Icons.Outlined.BatteryChargingFull, R.string.settings_constraint_charging)
                    ConstraintRow(Icons.Outlined.Timelapse, R.string.settings_constraint_backoff)
                }
            }

            ElevatedCard {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_manual_title)) },
                    supportingContent = { Text(stringResource(R.string.settings_manual_summary)) },
                    trailingContent = {
                        FilledTonalButton(onClick = onSyncNow, enabled = !syncState.isSyncing) {
                            Text(stringResource(R.string.action_sync_now))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

            Text(
                text = stringResource(R.string.settings_backend_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionTitle(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun ConstraintRow(icon: ImageVector, textRes: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small))
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SyncSettingsPreview() {
    SyncVaultTheme {
        SyncSettingsScreen(
            syncState = SyncState(lastSyncedAt = 0L),
            onPeriodicSyncToggled = {},
            onSyncNow = {},
            onBack = {}
        )
    }
}
