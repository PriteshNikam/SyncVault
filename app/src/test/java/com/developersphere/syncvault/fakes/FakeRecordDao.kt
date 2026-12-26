package com.developersphere.syncvault.fakes

import com.developersphere.syncvault.data.local.RecordDao
import com.developersphere.syncvault.data.local.RecordEntity
import com.developersphere.syncvault.data.local.RecordSummaryRow
import com.developersphere.syncvault.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeRecordDao : RecordDao() {

    private val records = MutableStateFlow<Map<String, RecordEntity>>(emptyMap())

    val all: List<RecordEntity> get() = records.value.values.toList()

    fun record(id: String): RecordEntity? = records.value[id]

    override fun observeActiveRecords(): Flow<List<RecordSummaryRow>> = records.map { map ->
        map.values
            .filterNot { it.isDeleted }
            .sortedByDescending { it.updatedAt }
            .map { RecordSummaryRow(it.id, it.title, it.tag, it.updatedAt, it.syncStatus) }
    }

    override suspend fun getActiveRecord(id: String): RecordEntity? =
        records.value[id]?.takeUnless { it.isDeleted }

    override suspend fun getRecord(id: String): RecordEntity? = records.value[id]

    override suspend fun getUnsyncedRecords(): List<RecordEntity> =
        records.value.values.filter { it.syncStatus != SyncStatus.SYNCED }.sortedBy { it.updatedAt }

    override suspend fun upsert(record: RecordEntity) {
        records.update { it + (record.id to record) }
    }

    override suspend fun upsertAll(records: List<RecordEntity>) {
        records.forEach { upsert(it) }
    }

    override suspend fun softDelete(id: String, updatedAt: Long) {
        edit(id) { it.copy(isDeleted = true, syncStatus = SyncStatus.PENDING, updatedAt = updatedAt) }
    }

    override suspend fun updateStatusIfUnchanged(id: String, updatedAt: Long, status: SyncStatus) {
        edit(id) { if (it.updatedAt == updatedAt) it.copy(syncStatus = status) else it }
    }

    override suspend fun purgeIfUnchanged(id: String, updatedAt: Long) {
        records.update { map ->
            val current = map[id]
            if (current != null && current.isDeleted && current.updatedAt == updatedAt) map - id else map
        }
    }

    override suspend fun deleteByIds(ids: List<String>) {
        records.update { it - ids.toSet() }
    }

    private fun edit(id: String, transform: (RecordEntity) -> RecordEntity) {
        records.update { map ->
            val current = map[id] ?: return@update map
            map + (id to transform(current))
        }
    }
}
