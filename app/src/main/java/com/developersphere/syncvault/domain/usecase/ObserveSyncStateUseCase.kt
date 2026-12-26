package com.developersphere.syncvault.domain.usecase

import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSyncStateUseCase @Inject constructor(
    private val syncScheduler: SyncScheduler
) {
    operator fun invoke(): Flow<SyncState> = syncScheduler.observeSyncState()
}
