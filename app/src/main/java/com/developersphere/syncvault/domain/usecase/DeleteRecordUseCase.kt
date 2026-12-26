package com.developersphere.syncvault.domain.usecase

import com.developersphere.syncvault.domain.repository.RecordRepository
import javax.inject.Inject

class DeleteRecordUseCase @Inject constructor(
    private val repository: RecordRepository
) {
    suspend operator fun invoke(id: String) = repository.deleteRecord(id)
}
