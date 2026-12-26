package com.developersphere.syncvault.presentation.records.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.presentation.common.rememberRelativeTime

@Composable
fun SyncStatusBanner(
    syncState: SyncState,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
            modifier = Modifier.padding(
                horizontal = dimensionResource(R.dimen.spacing_medium),
                vertical = dimensionResource(R.dimen.spacing_small)
            )
        ) {
            val iconModifier = Modifier.size(dimensionResource(R.dimen.banner_icon_size))
            when {
                syncState.isSyncing -> CircularProgressIndicator(
                    strokeWidth = dimensionResource(R.dimen.progress_stroke_width),
                    modifier = Modifier.size(dimensionResource(R.dimen.progress_small_size))
                )

                syncState.lastAttemptFailed -> Icon(Icons.Outlined.CloudOff, null, iconModifier)
                syncState.isWaitingForConstraints -> Icon(Icons.Outlined.CloudQueue, null, iconModifier)
                else -> Icon(Icons.Outlined.CloudDone, null, iconModifier)
            }
            Text(
                text = syncState.label(),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun SyncState.label(): String = when {
    isSyncing -> stringResource(R.string.sync_in_progress)
    lastAttemptFailed -> stringResource(R.string.sync_last_failed)
    isWaitingForConstraints -> stringResource(R.string.sync_waiting_for_network)
    lastSyncedAt != null -> stringResource(R.string.sync_last_synced, rememberRelativeTime(lastSyncedAt))
    else -> stringResource(R.string.sync_never)
}
