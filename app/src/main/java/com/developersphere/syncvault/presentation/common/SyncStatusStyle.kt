package com.developersphere.syncvault.presentation.common

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.SyncStatus

@Immutable
data class SyncStatusStyle(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
fun SyncStatus.style(): SyncStatusStyle = when (this) {
    SyncStatus.PENDING -> SyncStatusStyle(
        labelRes = R.string.status_pending,
        icon = Icons.Outlined.CloudUpload,
        containerColor = colorResource(R.color.status_pending_container),
        contentColor = colorResource(R.color.status_on_pending_container)
    )

    SyncStatus.SYNCED -> SyncStatusStyle(
        labelRes = R.string.status_synced,
        icon = Icons.Outlined.CloudDone,
        containerColor = colorResource(R.color.status_synced_container),
        contentColor = colorResource(R.color.status_on_synced_container)
    )

    SyncStatus.FAILED -> SyncStatusStyle(
        labelRes = R.string.status_failed,
        icon = Icons.Outlined.CloudOff,
        containerColor = colorResource(R.color.status_failed_container),
        contentColor = colorResource(R.color.status_on_failed_container)
    )
}
