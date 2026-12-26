package com.developersphere.syncvault.domain.model

// list rows never need the body, so it stays encrypted until a record is opened
data class RecordSummary(
    val id: String,
    val title: String,
    val tag: String,
    val updatedAt: Long,
    val syncStatus: SyncStatus
)
