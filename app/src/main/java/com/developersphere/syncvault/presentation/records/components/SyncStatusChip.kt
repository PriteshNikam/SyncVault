package com.developersphere.syncvault.presentation.records.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.presentation.common.style

@Composable
fun SyncStatusChip(
    status: SyncStatus,
    modifier: Modifier = Modifier
) {
    val style = status.style()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(dimensionResource(R.dimen.chip_corner_radius)))
            .background(style.containerColor)
            .padding(
                horizontal = dimensionResource(R.dimen.chip_horizontal_padding),
                vertical = dimensionResource(R.dimen.chip_vertical_padding)
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xs))
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = style.contentColor,
            modifier = Modifier.size(dimensionResource(R.dimen.chip_icon_size))
        )
        Text(
            text = stringResource(style.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = style.contentColor
        )
    }
}
