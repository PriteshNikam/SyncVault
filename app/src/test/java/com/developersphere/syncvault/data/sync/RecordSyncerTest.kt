package com.developersphere.syncvault.data.sync

import com.developersphere.syncvault.data.local.RecordEntity
import com.developersphere.syncvault.data.remote.dto.RecordDto
import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.fakes.FakeRecordDao
import com.developersphere.syncvault.fakes.FakeSyncPreferences
import com.developersphere.syncvault.fakes.FakeTextCipher
import com.developersphere.syncvault.fakes.FakeTokenStore
import com.developersphere.syncvault.fakes.FakeVaultApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class RecordSyncerTest {

    private val dispatcher = StandardTestDispatcher()
    private val dao = FakeRecordDao()
    private val api = FakeVaultApi()
    private val cipher = FakeTextCipher()
    private val tokenStore = FakeTokenStore(token = "existing")
    private val preferences = FakeSyncPreferences()
    private val syncer = RecordSyncer(dao, api, cipher, tokenStore, preferences, dispatcher)

    @Test
    fun `pushes decrypted pending records and marks them synced`() = runTest(dispatcher) {
        dao.upsert(entity("1", body = "secret"))
        dao.upsert(entity("2", status = SyncStatus.FAILED))

        val outcome = syncer.sync()

        assertEquals(SyncOutcome.Success(pushed = 2, rejected = 0, pulled = 0), outcome)
        assertEquals("secret", api.pushedRequests.single().records.first { it.id == "1" }.body)
        assertTrue(dao.all.all { it.syncStatus == SyncStatus.SYNCED })
        assertEquals(api.serverTime, preferences.getLastSyncedAt())
    }

    @Test
    fun `nothing is pushed when everything is already synced`() = runTest(dispatcher) {
        dao.upsert(entity("1", status = SyncStatus.SYNCED))

        val outcome = syncer.sync()

        assertEquals(SyncOutcome.Success(pushed = 0, rejected = 0, pulled = 0), outcome)
        assertTrue(api.pushedRequests.isEmpty())
    }

    @Test
    fun `acknowledged deletes are purged locally`() = runTest(dispatcher) {
        dao.upsert(entity("1", deleted = true))

        syncer.sync()

        assertTrue(api.pushedRequests.single().records.single().deleted)
        assertNull(dao.record("1"))
    }

    @Test
    fun `rejected records are marked failed`() = runTest(dispatcher) {
        dao.upsert(entity("1"))
        dao.upsert(entity("2"))
        api.rejectIds = setOf("2")

        val outcome = syncer.sync()

        assertEquals(SyncOutcome.Success(pushed = 1, rejected = 1, pulled = 0), outcome)
        assertEquals(SyncStatus.SYNCED, dao.record("1")?.syncStatus)
        assertEquals(SyncStatus.FAILED, dao.record("2")?.syncStatus)
    }

    @Test
    fun `network error marks records failed and asks for retry`() = runTest(dispatcher) {
        dao.upsert(entity("1"))
        api.pushError = IOException("offline")

        val outcome = syncer.sync()

        assertTrue(outcome is SyncOutcome.Retry)
        assertEquals(SyncStatus.FAILED, dao.record("1")?.syncStatus)
    }

    @Test
    fun `server error is retried`() = runTest(dispatcher) {
        dao.upsert(entity("1"))
        api.pushError = httpError(500)

        assertTrue(syncer.sync() is SyncOutcome.Retry)
    }

    @Test
    fun `unauthorised clears the token and retries`() = runTest(dispatcher) {
        dao.upsert(entity("1"))
        api.pushError = httpError(401)

        val outcome = syncer.sync()

        assertTrue(outcome is SyncOutcome.Retry)
        assertNull(tokenStore.getToken())
    }

    @Test
    fun `client error is not retried`() = runTest(dispatcher) {
        dao.upsert(entity("1"))
        api.pushError = httpError(400)

        assertTrue(syncer.sync() is SyncOutcome.Failure)
    }

    @Test
    fun `registers the device when there is no token`() = runTest(dispatcher) {
        tokenStore.clear()

        syncer.sync()

        assertEquals(1, api.registerCalls)
        assertEquals("token-1", tokenStore.getToken())
    }

    @Test
    fun `edit made while pushing stays pending`() = runTest(dispatcher) {
        dao.upsert(entity("1", updatedAt = 10L))
        api.onPush = {
            runBlocking { dao.upsert(entity("1", body = "newer", updatedAt = 11L)) }
        }

        syncer.sync()

        assertEquals(SyncStatus.PENDING, dao.record("1")?.syncStatus)
        assertEquals(11L, dao.record("1")?.updatedAt)
    }

    @Test
    fun `undecryptable record is skipped and marked failed`() = runTest(dispatcher) {
        dao.upsert(entity("1", body = "ok"))
        dao.upsert(entity("2", body = "broken"))
        cipher.failDecryptFor = setOf(cipher.encrypt("broken"))

        val outcome = syncer.sync()

        assertEquals(SyncOutcome.Success(pushed = 1, rejected = 1, pulled = 0), outcome)
        assertEquals(listOf("1"), api.pushedRequests.single().records.map { it.id })
        assertEquals(SyncStatus.FAILED, dao.record("2")?.syncStatus)
    }

    @Test
    fun `pull stores new remote records encrypted`() = runTest(dispatcher) {
        api.remoteRecords = listOf(remote("r1", body = "from server", updatedAt = 50L))

        val outcome = syncer.sync()

        assertEquals(SyncOutcome.Success(pushed = 0, rejected = 0, pulled = 1), outcome)
        val stored = dao.record("r1")
        assertEquals(cipher.encrypt("from server"), stored?.encryptedBody)
        assertEquals(SyncStatus.SYNCED, stored?.syncStatus)
    }

    @Test
    fun `pull never overwrites a local unsynced edit`() = runTest(dispatcher) {
        dao.upsert(entity("1", body = "local", updatedAt = 10L))
        api.pushError = null
        api.rejectIds = setOf("1")
        api.remoteRecords = listOf(remote("1", body = "remote", updatedAt = 99L))

        syncer.sync()

        assertEquals(cipher.encrypt("local"), dao.record("1")?.encryptedBody)
    }

    @Test
    fun `remote delete removes a synced local record`() = runTest(dispatcher) {
        dao.upsert(entity("1", status = SyncStatus.SYNCED))
        api.remoteRecords = listOf(remote("1", updatedAt = 99L, deleted = true))

        syncer.sync()

        assertNull(dao.record("1"))
    }

    private fun entity(
        id: String,
        body: String = "body-$id",
        status: SyncStatus = SyncStatus.PENDING,
        updatedAt: Long = 1L,
        deleted: Boolean = false
    ) = RecordEntity(
        id = id,
        title = "title-$id",
        encryptedBody = cipher.encrypt(body),
        tag = "tag",
        updatedAt = updatedAt,
        syncStatus = status,
        isDeleted = deleted
    )

    private fun remote(
        id: String,
        body: String = "body",
        updatedAt: Long,
        deleted: Boolean = false
    ) = RecordDto(id, "remote-$id", body, "tag", updatedAt, deleted)

    private fun httpError(code: Int) = HttpException(
        Response.error<Any>(code, "{}".toResponseBody("application/json".toMediaType()))
    )
}
