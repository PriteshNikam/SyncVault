package com.developersphere.syncvault.data.remote

import com.developersphere.syncvault.data.remote.dto.DeviceRegistrationRequest
import com.developersphere.syncvault.data.remote.dto.RecordDto
import com.developersphere.syncvault.data.remote.dto.RecordsResponse
import com.developersphere.syncvault.data.remote.dto.SyncRequest
import com.developersphere.syncvault.data.remote.dto.SyncResponse
import com.developersphere.syncvault.data.remote.dto.TokenResponse
import com.developersphere.syncvault.data.remote.mock.MockVaultInterceptor
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MockVaultInterceptorTest {

    private val gson = Gson()
    private var now = 100L

    private fun client(serverErrorRate: Float = 0f, rejectionRate: Float = 0f): OkHttpClient {
        val interceptor = MockVaultInterceptor(
            gson = gson,
            random = Random(42),
            latencyMs = 0L..0L,
            serverErrorRate = serverErrorRate,
            rejectionRate = rejectionRate,
            clock = { now }
        )
        return OkHttpClient.Builder().addInterceptor(interceptor).build()
    }

    @Test
    fun `register returns a token`() {
        val response = client().post("auth/device", DeviceRegistrationRequest("device-123"))

        assertEquals(200, response.code)
        val token = response.parse<TokenResponse>().token
        assertTrue(token.startsWith("mock-device-1"))
    }

    @Test
    fun `sync without a token is unauthorised`() {
        val response = client().post("records/sync", SyncRequest(listOf(record("1"))))

        assertEquals(401, response.code)
    }

    @Test
    fun `sync accepts records and echoes their versions`() {
        val client = client()
        val token = client.register()

        val response = client.post("records/sync", SyncRequest(listOf(record("1"), record("2"))), token)

        assertEquals(200, response.code)
        val body = response.parse<SyncResponse>()
        assertEquals(listOf("1", "2"), body.accepted?.map { it.id })
        assertEquals(listOf(5L, 5L), body.accepted?.map { it.updatedAt })
        assertTrue(body.rejected.orEmpty().isEmpty())
        assertEquals(now, body.serverTime)
    }

    @Test
    fun `rejection rate of one rejects every record`() {
        val client = client(rejectionRate = 1f)
        val token = client.register()

        val body = client.post("records/sync", SyncRequest(listOf(record("1"))), token)
            .parse<SyncResponse>()

        assertTrue(body.accepted.orEmpty().isEmpty())
        assertEquals(listOf("1"), body.rejected?.map { it.id })
    }

    @Test
    fun `fetch returns only records received after since`() {
        val client = client()
        val token = client.register()
        client.post("records/sync", SyncRequest(listOf(record("old"))), token).close()
        now = 200L
        client.post("records/sync", SyncRequest(listOf(record("new"))), token).close()

        val body = client.get("records?since=150", token).parse<RecordsResponse>()

        assertEquals(listOf("new"), body.records?.map { it.id })
    }

    @Test
    fun `server error rate of one always fails with 500`() {
        val response = client(serverErrorRate = 1f).post("auth/device", DeviceRegistrationRequest("d"))

        assertEquals(500, response.code)
    }

    @Test
    fun `unknown endpoint returns 404`() {
        val client = client()
        val token = client.register()

        assertEquals(404, client.get("nope", token).code)
    }

    @Test
    fun `malformed body is a bad request`() {
        val request = Request.Builder()
            .url(VaultApi.BASE_URL + "auth/device")
            .post("not json".toRequestBody(JSON))
            .build()

        assertEquals(400, client().newCall(request).execute().code)
    }

    private fun OkHttpClient.register(): String =
        post("auth/device", DeviceRegistrationRequest("device")).parse<TokenResponse>().token

    private fun OkHttpClient.post(path: String, body: Any, token: String? = null): Response {
        val request = Request.Builder()
            .url(VaultApi.BASE_URL + path)
            .post(gson.toJson(body).toRequestBody(JSON))
            .withToken(token)
            .build()
        return newCall(request).execute()
    }

    private fun OkHttpClient.get(path: String, token: String): Response {
        val request = Request.Builder()
            .url(VaultApi.BASE_URL + path)
            .withToken(token)
            .build()
        return newCall(request).execute()
    }

    private fun Request.Builder.withToken(token: String?) = apply {
        if (token != null) header(AuthInterceptor.HEADER_AUTHORIZATION, "Bearer $token")
    }

    private inline fun <reified T> Response.parse(): T =
        use { gson.fromJson(it.body?.string(), T::class.java) }

    private fun record(id: String) = RecordDto(id, "title", "body", "tag", 5L, false)

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
