package com.developersphere.syncvault.domain.usecase

import com.developersphere.syncvault.domain.model.VaultRecord
import com.developersphere.syncvault.domain.repository.RecordRepository
import javax.inject.Inject

class GetRecordUseCase @Inject constructor(
    private val repository: RecordRepository
) {
    suspend operator fun invoke(id: String): VaultRecord? = repository.getRecord(id)
}
