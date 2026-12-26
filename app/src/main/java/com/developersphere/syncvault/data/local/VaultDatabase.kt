package com.developersphere.syncvault.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecordEntity::class],
    version = 1,
    exportSchema = true
)
abstract class VaultDatabase : RoomDatabase() {

    abstract fun recordDao(): RecordDao

    companion object {
        const val DATABASE_NAME = "sync_vault.db"
    }
}
