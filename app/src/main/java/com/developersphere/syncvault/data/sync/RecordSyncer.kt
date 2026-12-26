package com.developersphere.syncvault.data.sync

import android.util.Log
import com.developersphere.syncvault.data.local.RecordDao
import com.developersphere.syncvault.data.local.RecordEntity
import com.developersphere.syncvault.data.local.RecordVersion
import com.developersphere.syncvault.data.local.SyncPreferences
import com.developersphere.syncvault.data.local.toVersion
import com.developersphere.syncvault.data.remote.VaultApi
import com.developersphere.syncvault.data.remote.dto.DeviceRegistrationRequest
import com.developersphere.syncvault.data.remote.dto.RecordDto
import com.developersphere.syncvault.data.remote.dto.SyncRequest
import com.developersphere.syncvault.data.security.TextCipher
import com.developersphere.syncvault.data.security.TokenStore
import com.developersphere.syncvault.di.IoDispatcher
import com.developersphere.syncvault.domain.model.SyncStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class RecordSyncer @Inject constructor(
    private val recordDao: RecordDao,
    private val api: VaultApi,
    private val cipher: TextCipher,
    private val tokenStore: TokenStore,
    private val syncPreferences: SyncPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {

    // periodic and one-off workers can overlap, only one push runs at a time
    private val mutex = Mutex()

    suspend fun sync(): SyncOutcome = mutex.withLock {
        withContext(ioDispatcher) {
            val unsynced = recordDao.getUnsyncedRecords()
            try {
                ensureToken()
                val (pushed, rejected) = push(unsynced)
                val pulled = pull()
                SyncOutcome.Success(pushed = pushed, rejected = rejected, pulled = pulled)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                recordDao.markFailed(unsynced.map { it.toVersion() })
                SyncOutcome.Retry(e)
            } catch (e: HttpException) {
                recordDao.markFailed(unsynced.map { it.toVersion() })
                handleHttpError(e)
            } catch (e: Exception) {
                // malformed response or keystore trouble, retrying won't help
                Log.e(TAG, "Sync aborted", e)
                recordDao.markFailed(unsynced.map { it.toVersion() })
                SyncOutcome.Failure(e)
            }
        }
    }

    private suspend fun ensureToken() {
        if (tokenStore.getToken() != null) return
        val response = api.registerDevice(DeviceRegistrationRequest(UUID.randomUUID().toString()))
        tokenStore.saveToken(response.token)
    }

    private suspend fun push(unsynced: List<RecordEntity>): Pair<Int, Int> {
        if (unsynced.isEmpty()) return 0 to 0

        val unreadable = mutableListOf<RecordVersion>()
        val payload = unsynced.mapNotNull { entity ->
            try {
                entity.toDto(cipher.decrypt(entity.encryptedBody))
            } catch (e: GeneralSecurityException) {
                Log.w(TAG, "Skipping record ${entity.id}, body could not be decrypted", e)
                unreadable += entity.toVersion()
                null
            }
        }
        if (payload.isEmpty()) {
            recordDao.markFailed(unreadable)
            return 0 to unreadable.size
        }

        val response = api.pushRecords(SyncRequest(payload))
        val accepted = response.accepted.orEmpty().map { RecordVersion(it.id, it.updatedAt) }
        val rejected = response.rejected.orEmpty().map { RecordVersion(it.id, it.updatedAt) }
        val deletedIds = unsynced.filter { it.isDeleted }.mapTo(HashSet()) { it.id }

        recordDao.applyPushResult(
            accepted = accepted,
            deletedIds = deletedIds,
            rejected = rejected + unreadable
        )
        syncPreferences.setLastSyncedAt(response.serverTime)
        return accepted.size to rejected.size + unreadable.size
    }

    private suspend fun pull(): Int {
        val since = syncPreferences.getLastSyncedAt() ?: 0L
        val response = api.fetchRecords(since)
        val remote = response.records.orEmpty()

        val (deleted, active) = remote.partition { it.deleted }
        val upserts = active.mapNotNull { dto ->
            try {
                dto.toEntity(cipher.encrypt(dto.body))
            } catch (e: GeneralSecurityException) {
                Log.w(TAG, "Could not store remote record ${dto.id}", e)
                null
            }
        }
        recordDao.applyRemoteChanges(upserts, deleted.map { it.id })
        syncPreferences.setLastSyncedAt(response.serverTime)
        return upserts.size + deleted.size
    }

    private fun handleHttpError(e: HttpException): SyncOutcome = when {
        e.code() == HTTP_UNAUTHORIZED -> {
            tokenStore.clear()
            SyncOutcome.Retry(e)
        }
        e.code() >= HTTP_SERVER_ERROR || e.code() == HTTP_TOO_MANY_REQUESTS -> SyncOutcome.Retry(e)
        else -> SyncOutcome.Failure(e)
    }

    private fun RecordEntity.toDto(body: String) = RecordDto(
        id = id,
        title = title,
        body = body,
        tag = tag,
        updatedAt = updatedAt,
        deleted = isDeleted
    )

    private fun RecordDto.toEntity(encryptedBody: String) = RecordEntity(
        id = id,
        title = title,
        encryptedBody = encryptedBody,
        tag = tag,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED,
        isDeleted = false
    )

    private companion object {
        const val TAG = "RecordSyncer"
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_TOO_MANY_REQUESTS = 429
        const val HTTP_SERVER_ERROR = 500
    }
}
