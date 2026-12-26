package com.developersphere.syncvault.domain.usecase

import com.developersphere.syncvault.domain.model.RecordInputError
import com.developersphere.syncvault.domain.model.VaultRecord
import com.developersphere.syncvault.domain.repository.RecordRepository
import javax.inject.Inject

class SaveRecordUseCase @Inject constructor(
    private val repository: RecordRepository
) {

    suspend operator fun invoke(
        id: String?,
        title: String,
        body: String,
        tag: String
    ): SaveRecordResult {
        val cleanTitle = title.trim()
        val cleanTag = tag.trim().lowercase()
        val errors = validate(cleanTitle, body, cleanTag)
        if (errors.isNotEmpty()) return SaveRecordResult.Invalid(errors)

        val record = repository.saveRecord(id, cleanTitle, body, cleanTag)
        return SaveRecordResult.Success(record)
    }

    private fun validate(title: String, body: String, tag: String): Set<RecordInputError> =
        buildSet {
            when {
                title.isEmpty() -> add(RecordInputError.TITLE_REQUIRED)
                title.length > MAX_TITLE_LENGTH -> add(RecordInputError.TITLE_TOO_LONG)
            }
            when {
                body.isBlank() -> add(RecordInputError.BODY_REQUIRED)
                body.length > MAX_BODY_LENGTH -> add(RecordInputError.BODY_TOO_LONG)
            }
            if (tag.length > MAX_TAG_LENGTH) add(RecordInputError.TAG_TOO_LONG)
        }

    companion object {
        const val MAX_TITLE_LENGTH = 80
        const val MAX_BODY_LENGTH = 5000
        const val MAX_TAG_LENGTH = 24
    }
}

sealed interface SaveRecordResult {
    data class Success(val record: VaultRecord) : SaveRecordResult
    data class Invalid(val errors: Set<RecordInputError>) : SaveRecordResult
}
