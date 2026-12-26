package com.developersphere.syncvault.domain

import com.developersphere.syncvault.domain.model.RecordInputError
import com.developersphere.syncvault.domain.usecase.SaveRecordResult
import com.developersphere.syncvault.domain.usecase.SaveRecordUseCase
import com.developersphere.syncvault.fakes.FakeRecordRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveRecordUseCaseTest {

    private val repository = FakeRecordRepository()
    private val saveRecord = SaveRecordUseCase(repository)

    @Test
    fun `too long values are rejected`() = runTest {
        val result = saveRecord(
            id = null,
            title = "t".repeat(SaveRecordUseCase.MAX_TITLE_LENGTH + 1),
            body = "b".repeat(SaveRecordUseCase.MAX_BODY_LENGTH + 1),
            tag = "g".repeat(SaveRecordUseCase.MAX_TAG_LENGTH + 1)
        )

        assertEquals(
            SaveRecordResult.Invalid(
                setOf(
                    RecordInputError.TITLE_TOO_LONG,
                    RecordInputError.BODY_TOO_LONG,
                    RecordInputError.TAG_TOO_LONG
                )
            ),
            result
        )
        assertTrue(repository.savedRecords.isEmpty())
    }

    @Test
    fun `body whitespace is kept as typed`() = runTest {
        val result = saveRecord(null, "Keys", "  line one\n  line two", "")

        assertEquals("  line one\n  line two", (result as SaveRecordResult.Success).record.body)
    }

    @Test
    fun `whitespace only title is required`() = runTest {
        val result = saveRecord(null, "   ", "body", "")

        assertEquals(SaveRecordResult.Invalid(setOf(RecordInputError.TITLE_REQUIRED)), result)
    }
}
