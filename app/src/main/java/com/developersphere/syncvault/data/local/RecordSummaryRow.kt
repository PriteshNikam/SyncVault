package com.developersphere.syncvault.data.local

import com.developersphere.syncvault.domain.model.SyncStatus

data class RecordSummaryRow(
    val id: String,
    val title: String,
    val tag: String,
    val updatedAt: Long,
    val syncStatus: SyncStatus
)
