package com.developersphere.syncvault.data.repository

import com.developersphere.syncvault.data.local.RecordDao
import com.developersphere.syncvault.data.local.RecordEntity
import com.developersphere.syncvault.data.local.toDomain
import com.developersphere.syncvault.data.security.TextCipher
import com.developersphere.syncvault.di.IoDispatcher
import com.developersphere.syncvault.domain.model.RecordSummary
import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.domain.model.VaultRecord
import com.developersphere.syncvault.domain.repository.RecordRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

class RecordRepositoryImpl @Inject constructor(
    private val recordDao: RecordDao,
    private val cipher: TextCipher,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : RecordRepository {

    override fun observeRecords(): Flow<List<RecordSummary>> =
        recordDao.observeActiveRecords().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getRecord(id: String): VaultRecord? = withContext(ioDispatcher) {
        recordDao.getActiveRecord(id)?.let { entity ->
            entity.toDomain(body = cipher.decrypt(entity.encryptedBody))
        }
    }

    override suspend fun saveRecord(
        id: String?,
        title: String,
        body: String,
        tag: String
    ): VaultRecord = withContext(ioDispatcher) {
        val existing = id?.let { recordDao.getRecord(it) }
        // keep updatedAt strictly increasing, the syncer relies on it to detect newer edits
        val updatedAt = maxOf(System.currentTimeMillis(), (existing?.updatedAt ?: 0L) + 1)

        val entity = RecordEntity(
            id = id ?: UUID.randomUUID().toString(),
            title = title,
            encryptedBody = cipher.encrypt(body),
            tag = tag,
            updatedAt = updatedAt,
            syncStatus = SyncStatus.PENDING,
            isDeleted = false
        )
        recordDao.upsert(entity)
        entity.toDomain(body)
    }

    override suspend fun deleteRecord(id: String) = withContext(ioDispatcher) {
        val existing = recordDao.getRecord(id) ?: return@withContext
        val updatedAt = maxOf(System.currentTimeMillis(), existing.updatedAt + 1)
        recordDao.softDelete(id, updatedAt)
    }
}
