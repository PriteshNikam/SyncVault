package com.developersphere.syncvault.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.developersphere.syncvault.data.local.SyncPreferences
import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.sync.SyncScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val syncPreferences: SyncPreferences
) : SyncScheduler {

    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    override fun observeSyncState(): Flow<SyncState> = combine(
        workManager.getWorkInfosForUniqueWorkFlow(ONE_TIME_SYNC_WORK),
        workManager.getWorkInfosForUniqueWorkFlow(PERIODIC_SYNC_WORK),
        syncPreferences.observeLastSyncedAt(),
        syncPreferences.observePeriodicSyncEnabled()
    ) { oneTime, periodic, lastSyncedAt, periodicEnabled ->
        val all = oneTime + periodic
        SyncState(
            isSyncing = all.any { it.state == WorkInfo.State.RUNNING },
            isWaitingForConstraints = oneTime.any { it.state == WorkInfo.State.ENQUEUED },
            lastSyncedAt = lastSyncedAt,
            lastAttemptFailed = oneTime.any { it.state == WorkInfo.State.FAILED } ||
                all.any { it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount > 0 },
            periodicSyncEnabled = periodicEnabled
        )
    }.distinctUntilChanged()

    override fun syncNow() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_DELAY_SECONDS, TimeUnit.SECONDS)
            .build()

        workManager.enqueueUniqueWork(ONE_TIME_SYNC_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    override suspend fun setPeriodicSyncEnabled(enabled: Boolean) {
        syncPreferences.setPeriodicSyncEnabled(enabled)
        if (enabled) schedulePeriodicSync() else workManager.cancelUniqueWork(PERIODIC_SYNC_WORK)
    }

    override suspend fun restorePeriodicSync() {
        if (syncPreferences.isPeriodicSyncEnabled()) schedulePeriodicSync()
    }

    private fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(
            SyncScheduler.PERIODIC_INTERVAL_MINUTES, TimeUnit.MINUTES
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED)
                    .setRequiresCharging(true)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_DELAY_SECONDS, TimeUnit.SECONDS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        const val PERIODIC_SYNC_WORK = "periodic_record_sync"
        const val ONE_TIME_SYNC_WORK = "one_time_record_sync"
        const val BACKOFF_DELAY_SECONDS = 30L
    }
}
