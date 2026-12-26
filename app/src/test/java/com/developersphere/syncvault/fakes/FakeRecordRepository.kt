package com.developersphere.syncvault.fakes

import com.developersphere.syncvault.domain.model.RecordSummary
import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.domain.model.VaultRecord
import com.developersphere.syncvault.domain.repository.RecordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeRecordRepository : RecordRepository {

    private val records = MutableStateFlow<Map<String, VaultRecord>>(emptyMap())

    var observeError: Exception? = null
    var saveError: Exception? = null
    var deleteError: Exception? = null
    val savedRecords = mutableListOf<VaultRecord>()
    private var nextId = 1

    fun setRecords(vararg items: VaultRecord) {
        records.value = items.associateBy { it.id }
    }

    override fun observeRecords(): Flow<List<RecordSummary>> {
        observeError?.let { error -> return flow { throw error } }
        return records.map { map ->
            map.values.map { RecordSummary(it.id, it.title, it.tag, it.updatedAt, it.syncStatus) }
        }
    }

    override suspend fun getRecord(id: String): VaultRecord? = records.value[id]

    override suspend fun saveRecord(id: String?, title: String, body: String, tag: String): VaultRecord {
        saveError?.let { throw it }
        val record = VaultRecord(
            id = id ?: "id-${nextId++}",
            title = title,
            body = body,
            tag = tag,
            updatedAt = 0L,
            syncStatus = SyncStatus.PENDING
        )
        records.update { it + (record.id to record) }
        savedRecords += record
        return record
    }

    override suspend fun deleteRecord(id: String) {
        deleteError?.let { throw it }
        records.update { it - id }
    }
}
