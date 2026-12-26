package com.developersphere.syncvault.di

import com.developersphere.syncvault.data.local.SyncPreferences
import com.developersphere.syncvault.data.local.SyncPreferencesImpl
import com.developersphere.syncvault.data.repository.RecordRepositoryImpl
import com.developersphere.syncvault.data.sync.WorkManagerSyncScheduler
import com.developersphere.syncvault.domain.repository.RecordRepository
import com.developersphere.syncvault.domain.sync.SyncScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRecordRepository(impl: RecordRepositoryImpl): RecordRepository

    @Binds
    abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler

    @Binds
    abstract fun bindSyncPreferences(impl: SyncPreferencesImpl): SyncPreferences
}
