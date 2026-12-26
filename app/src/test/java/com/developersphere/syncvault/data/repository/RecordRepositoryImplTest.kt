package com.developersphere.syncvault.data.repository

import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.fakes.FakeRecordDao
import com.developersphere.syncvault.fakes.FakeTextCipher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordRepositoryImplTest {

    private val dispatcher = StandardTestDispatcher()
    private val dao = FakeRecordDao()
    private val cipher = FakeTextCipher()
    private val repository = RecordRepositoryImpl(dao, cipher, dispatcher)

    @Test
    fun `save stores encrypted body and marks record pending`() = runTest(dispatcher) {
        val record = repository.saveRecord(null, "Wifi", "hunter2", "home")

        val stored = dao.record(record.id)
        assertEquals(cipher.encrypt("hunter2"), stored?.encryptedBody)
        assertNotEquals("hunter2", stored?.encryptedBody)
        assertEquals(SyncStatus.PENDING, stored?.syncStatus)
        assertEquals("hunter2", record.body)
    }

    @Test
    fun `get record decrypts the body`() = runTest(dispatcher) {
        val saved = repository.saveRecord(null, "Bank", "1234", "finance")

        val loaded = repository.getRecord(saved.id)

        assertEquals("1234", loaded?.body)
        assertEquals("Bank", loaded?.title)
    }

    @Test
    fun `editing keeps id, resets to pending and moves updatedAt forward`() = runTest(dispatcher) {
        val saved = repository.saveRecord(null, "Bank", "1234", "finance")
        dao.updateStatusIfUnchanged(saved.id, saved.updatedAt, SyncStatus.SYNCED)

        val edited = repository.saveRecord(saved.id, "Bank", "5678", "finance")

        assertEquals(saved.id, edited.id)
        assertTrue(edited.updatedAt > saved.updatedAt)
        assertEquals(SyncStatus.PENDING, dao.record(saved.id)?.syncStatus)
        assertEquals(1, dao.all.size)
    }

    @Test
    fun `delete is soft and hides the record from the list`() = runTest(dispatcher) {
        val saved = repository.saveRecord(null, "Old", "secret", "")

        repository.deleteRecord(saved.id)

        val stored = dao.record(saved.id)
        assertTrue(stored?.isDeleted == true)
        assertEquals(SyncStatus.PENDING, stored?.syncStatus)
        assertTrue(repository.observeRecords().first().isEmpty())
        assertNull(repository.getRecord(saved.id))
    }

    @Test
    fun `deleting an unknown record does nothing`() = runTest(dispatcher) {
        repository.deleteRecord("missing")

        assertTrue(dao.all.isEmpty())
    }

    @Test
    fun `observe maps rows without touching the body`() = runTest(dispatcher) {
        repository.saveRecord(null, "One", "a", "x")
        cipher.failDecryptFor = dao.all.map { it.encryptedBody }.toSet()

        val summaries = repository.observeRecords().first()

        assertEquals(listOf("One"), summaries.map { it.title })
    }
}
