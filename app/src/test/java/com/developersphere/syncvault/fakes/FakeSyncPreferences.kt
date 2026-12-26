package com.developersphere.syncvault.fakes

import com.developersphere.syncvault.data.local.SyncPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSyncPreferences : SyncPreferences {

    private val lastSyncedAt = MutableStateFlow<Long?>(null)
    private val periodicEnabled = MutableStateFlow(true)

    override fun observeLastSyncedAt(): Flow<Long?> = lastSyncedAt

    override fun observePeriodicSyncEnabled(): Flow<Boolean> = periodicEnabled

    override suspend fun getLastSyncedAt(): Long? = lastSyncedAt.value

    override suspend fun setLastSyncedAt(timestamp: Long) {
        lastSyncedAt.value = timestamp
    }

    override suspend fun isPeriodicSyncEnabled(): Boolean = periodicEnabled.value

    override suspend fun setPeriodicSyncEnabled(enabled: Boolean) {
        periodicEnabled.value = enabled
    }
}
