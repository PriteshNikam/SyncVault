package com.developersphere.syncvault.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.developersphere.syncvault.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecordDao {

    @Query(
        "SELECT id, title, tag, updatedAt, syncStatus FROM records " +
            "WHERE isDeleted = 0 ORDER BY updatedAt DESC"
    )
    abstract fun observeActiveRecords(): Flow<List<RecordSummaryRow>>

    @Query("SELECT * FROM records WHERE id = :id AND isDeleted = 0")
    abstract suspend fun getActiveRecord(id: String): RecordEntity?

    @Query("SELECT * FROM records WHERE id = :id")
    abstract suspend fun getRecord(id: String): RecordEntity?

    @Query("SELECT * FROM records WHERE syncStatus != 'SYNCED' ORDER BY updatedAt ASC")
    abstract suspend fun getUnsyncedRecords(): List<RecordEntity>

    @Upsert
    abstract suspend fun upsert(record: RecordEntity)

    @Upsert
    abstract suspend fun upsertAll(records: List<RecordEntity>)

    @Query(
        "UPDATE records SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :updatedAt " +
            "WHERE id = :id"
    )
    abstract suspend fun softDelete(id: String, updatedAt: Long)

    @Query("UPDATE records SET syncStatus = :status WHERE id = :id AND updatedAt = :updatedAt")
    abstract suspend fun updateStatusIfUnchanged(id: String, updatedAt: Long, status: SyncStatus)

    @Query("DELETE FROM records WHERE id = :id AND updatedAt = :updatedAt AND isDeleted = 1")
    abstract suspend fun purgeIfUnchanged(id: String, updatedAt: Long)

    @Query("DELETE FROM records WHERE id IN (:ids)")
    abstract suspend fun deleteByIds(ids: List<String>)

    @Transaction
    open suspend fun applyPushResult(
        accepted: List<RecordVersion>,
        deletedIds: Set<String>,
        rejected: List<RecordVersion>
    ) {
        accepted.forEach { version ->
            if (version.id in deletedIds) {
                purgeIfUnchanged(version.id, version.updatedAt)
            } else {
                updateStatusIfUnchanged(version.id, version.updatedAt, SyncStatus.SYNCED)
            }
        }
        rejected.forEach { version ->
            updateStatusIfUnchanged(version.id, version.updatedAt, SyncStatus.FAILED)
        }
    }

    @Transaction
    open suspend fun markFailed(versions: List<RecordVersion>) {
        versions.forEach { updateStatusIfUnchanged(it.id, it.updatedAt, SyncStatus.FAILED) }
    }

    // local unsynced edits always win over what the server sends back
    @Transaction
    open suspend fun applyRemoteChanges(upserts: List<RecordEntity>, deletedIds: List<String>) {
        val toUpsert = upserts.filter { remote ->
            val local = getRecord(remote.id)
            local == null || (local.syncStatus == SyncStatus.SYNCED && local.updatedAt < remote.updatedAt)
        }
        val toDelete = deletedIds.filter { id ->
            getRecord(id)?.syncStatus == SyncStatus.SYNCED
        }
        if (toUpsert.isNotEmpty()) upsertAll(toUpsert)
        if (toDelete.isNotEmpty()) deleteByIds(toDelete)
    }
}
