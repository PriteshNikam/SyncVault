package com.developersphere.syncvault.data.sync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val recordSyncer: RecordSyncer
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        when (val outcome = recordSyncer.sync()) {
            is SyncOutcome.Success -> {
                Log.d(TAG, "Sync done: $outcome")
                Result.success()
            }

            is SyncOutcome.Retry -> {
                Log.w(TAG, "Sync attempt $runAttemptCount failed", outcome.cause)
                if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
            }

            is SyncOutcome.Failure -> {
                Log.e(TAG, "Sync failed", outcome.cause)
                Result.failure()
            }
        }

    private companion object {
        const val TAG = "SyncWorker"
        const val MAX_ATTEMPTS = 5
    }
}
