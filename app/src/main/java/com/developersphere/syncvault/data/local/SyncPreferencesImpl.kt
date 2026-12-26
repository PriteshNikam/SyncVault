package com.developersphere.syncvault.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.developersphere.syncvault.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncPreferencesImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : SyncPreferences {

    // opened lazily so the first disk read never lands on the main thread
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    override fun observeLastSyncedAt(): Flow<Long?> =
        observeKey(KEY_LAST_SYNCED_AT) { readLastSyncedAt() }

    override fun observePeriodicSyncEnabled(): Flow<Boolean> =
        observeKey(KEY_PERIODIC_SYNC) { prefs.getBoolean(KEY_PERIODIC_SYNC, true) }

    override suspend fun getLastSyncedAt(): Long? = withContext(ioDispatcher) {
        readLastSyncedAt()
    }

    override suspend fun setLastSyncedAt(timestamp: Long) = withContext(ioDispatcher) {
        prefs.edit { putLong(KEY_LAST_SYNCED_AT, timestamp) }
    }

    override suspend fun isPeriodicSyncEnabled(): Boolean = withContext(ioDispatcher) {
        prefs.getBoolean(KEY_PERIODIC_SYNC, true)
    }

    override suspend fun setPeriodicSyncEnabled(enabled: Boolean) = withContext(ioDispatcher) {
        prefs.edit { putBoolean(KEY_PERIODIC_SYNC, enabled) }
    }

    private fun readLastSyncedAt(): Long? =
        prefs.getLong(KEY_LAST_SYNCED_AT, NOT_SYNCED).takeIf { it != NOT_SYNCED }

    private fun <T> observeKey(key: String, read: () -> T): Flow<T> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            if (changedKey == key) trySend(read())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send(read())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged().flowOn(ioDispatcher)

    private companion object {
        const val PREFS_NAME = "sync_prefs"
        const val KEY_LAST_SYNCED_AT = "last_synced_at"
        const val KEY_PERIODIC_SYNC = "periodic_sync_enabled"
        const val NOT_SYNCED = -1L
    }
}
