package com.developersphere.syncvault.domain.sync

import com.developersphere.syncvault.domain.model.SyncState
import kotlinx.coroutines.flow.Flow

interface SyncScheduler {

    fun observeSyncState(): Flow<SyncState>

    fun syncNow()

    suspend fun setPeriodicSyncEnabled(enabled: Boolean)

    suspend fun restorePeriodicSync()

    companion object {
        const val PERIODIC_INTERVAL_MINUTES = 15L
    }
}
