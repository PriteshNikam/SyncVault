package com.developersphere.syncvault.di

import android.content.Context
import androidx.room.Room
import com.developersphere.syncvault.data.local.RecordDao
import com.developersphere.syncvault.data.local.VaultDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideVaultDatabase(@ApplicationContext context: Context): VaultDatabase =
        Room.databaseBuilder(context, VaultDatabase::class.java, VaultDatabase.DATABASE_NAME)
            .build()

    @Provides
    fun provideRecordDao(database: VaultDatabase): RecordDao = database.recordDao()
}
