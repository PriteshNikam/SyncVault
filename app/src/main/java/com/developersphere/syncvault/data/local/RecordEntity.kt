package com.developersphere.syncvault.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.developersphere.syncvault.domain.model.SyncStatus

@Entity(
    tableName = "records",
    indices = [Index("syncStatus"), Index("isDeleted", "updatedAt")]
)
data class RecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val encryptedBody: String,
    val tag: String,
    val updatedAt: Long,
    val syncStatus: SyncStatus,
    val isDeleted: Boolean = false
)
