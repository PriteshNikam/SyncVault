package com.developersphere.syncvault.domain.usecase

import com.developersphere.syncvault.domain.model.RecordSummary
import com.developersphere.syncvault.domain.repository.RecordRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveRecordsUseCase @Inject constructor(
    private val repository: RecordRepository
) {
    operator fun invoke(): Flow<List<RecordSummary>> = repository.observeRecords()
}
