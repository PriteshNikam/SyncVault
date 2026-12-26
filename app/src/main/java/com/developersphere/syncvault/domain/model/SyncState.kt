package com.developersphere.syncvault.domain.model

data class SyncState(
    val isSyncing: Boolean = false,
    val isWaitingForConstraints: Boolean = false,
    val lastSyncedAt: Long? = null,
    val lastAttemptFailed: Boolean = false,
    val periodicSyncEnabled: Boolean = true
)
