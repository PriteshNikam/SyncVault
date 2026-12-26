package com.developersphere.syncvault.data.sync

sealed interface SyncOutcome {

    data class Success(val pushed: Int, val rejected: Int, val pulled: Int) : SyncOutcome

    // network or server hiccup, worth retrying with backoff
    data class Retry(val cause: Throwable) : SyncOutcome

    data class Failure(val cause: Throwable) : SyncOutcome
}
