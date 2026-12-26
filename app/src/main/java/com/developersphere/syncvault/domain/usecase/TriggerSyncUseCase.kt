package com.developersphere.syncvault.domain.usecase

import com.developersphere.syncvault.domain.sync.SyncScheduler
import javax.inject.Inject

class TriggerSyncUseCase @Inject constructor(
    private val syncScheduler: SyncScheduler
) {
    operator fun invoke() = syncScheduler.syncNow()
}
