package com.developersphere.syncvault.domain.usecase

import com.developersphere.syncvault.domain.sync.SyncScheduler
import javax.inject.Inject

class SetPeriodicSyncUseCase @Inject constructor(
    private val syncScheduler: SyncScheduler
) {
    suspend operator fun invoke(enabled: Boolean) = syncScheduler.setPeriodicSyncEnabled(enabled)
}
