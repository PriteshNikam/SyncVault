package com.developersphere.syncvault.domain.repository

import com.developersphere.syncvault.domain.model.RecordSummary
import com.developersphere.syncvault.domain.model.VaultRecord
import kotlinx.coroutines.flow.Flow

interface RecordRepository {

    fun observeRecords(): Flow<List<RecordSummary>>

    suspend fun getRecord(id: String): VaultRecord?

    suspend fun saveRecord(id: String?, title: String, body: String, tag: String): VaultRecord

    suspend fun deleteRecord(id: String)
}
