package com.developersphere.syncvault.fakes

import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSyncScheduler : SyncScheduler {

    val state = MutableStateFlow(SyncState())
    var syncNowCalls = 0
        private set

    override fun observeSyncState(): Flow<SyncState> = state

    override fun syncNow() {
        syncNowCalls++
    }

    override suspend fun setPeriodicSyncEnabled(enabled: Boolean) {
        state.value = state.value.copy(periodicSyncEnabled = enabled)
    }

    override suspend fun restorePeriodicSync() = Unit
}
