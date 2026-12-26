package com.developersphere.syncvault.domain.model

data class VaultRecord(
    val id: String,
    val title: String,
    val body: String,
    val tag: String,
    val updatedAt: Long,
    val syncStatus: SyncStatus
)
