package com.developersphere.syncvault.data.local

import kotlinx.coroutines.flow.Flow

interface SyncPreferences {

    fun observeLastSyncedAt(): Flow<Long?>

    fun observePeriodicSyncEnabled(): Flow<Boolean>

    suspend fun getLastSyncedAt(): Long?

    suspend fun setLastSyncedAt(timestamp: Long)

    suspend fun isPeriodicSyncEnabled(): Boolean

    suspend fun setPeriodicSyncEnabled(enabled: Boolean)
}
