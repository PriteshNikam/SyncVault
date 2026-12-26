package com.developersphere.syncvault.data.remote.mock

import com.developersphere.syncvault.data.remote.AuthInterceptor
import com.developersphere.syncvault.data.remote.dto.DeviceRegistrationRequest
import com.developersphere.syncvault.data.remote.dto.RecordAckDto
import com.developersphere.syncvault.data.remote.dto.RecordDto
import com.developersphere.syncvault.data.remote.dto.RecordsResponse
import com.developersphere.syncvault.data.remote.dto.SyncRequest
import com.developersphere.syncvault.data.remote.dto.SyncResponse
import com.developersphere.syncvault.data.remote.dto.TokenResponse
import com.google.gson.Gson
import com.google.gson.JsonParseException
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

// Fake backend so the app runs without a server. Lives in memory, resets with the process.
@Singleton
class MockVaultInterceptor internal constructor(
    private val gson: Gson,
    private val random: Random,
    private val latencyMs: LongRange,
    private val serverErrorRate: Float,
    private val rejectionRate: Float,
    private val clock: () -> Long
) : Interceptor {

    @Inject
    constructor(gson: Gson) : this(
        gson = gson,
        random = Random.Default,
        latencyMs = 300L..1200L,
        serverErrorRate = 0.15f,
        rejectionRate = 0.05f,
        clock = System::currentTimeMillis
    )

    private val store = ConcurrentHashMap<String, StoredRecord>()
    private val issuedTokens = ConcurrentHashMap.newKeySet<String>()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        simulateLatency()

        if (random.nextFloat() < serverErrorRate) {
            return request.respond(500, ErrorBody("Internal server error"))
        }

        val path = request.url.encodedPath
        return when {
            request.method == "POST" && path == "/auth/device" -> register(request)
            !request.isAuthorised() -> request.respond(401, ErrorBody("Unauthorised"))
            request.method == "POST" && path == "/records/sync" -> sync(request)
            request.method == "GET" && path == "/records" -> fetch(request)
            else -> request.respond(404, ErrorBody("Not found"))
        }
    }

    private fun register(request: Request): Response {
        val body = request.parseBody<DeviceRegistrationRequest>()
            ?: return request.respond(400, ErrorBody("Missing device id"))
        val token = "mock-${body.deviceId.take(8)}-${UUID.randomUUID()}"
        issuedTokens += token
        return request.respond(200, TokenResponse(token))
    }

    private fun sync(request: Request): Response {
        val body = request.parseBody<SyncRequest>()
            ?: return request.respond(400, ErrorBody("Malformed sync request"))
        val now = clock()

        val (rejected, accepted) = body.records.partition { random.nextFloat() < rejectionRate }
        accepted.forEach { store[it.id] = StoredRecord(it, receivedAt = now) }

        return request.respond(
            200,
            SyncResponse(
                accepted = accepted.map { RecordAckDto(it.id, it.updatedAt) },
                rejected = rejected.map { RecordAckDto(it.id, it.updatedAt) },
                serverTime = now
            )
        )
    }

    private fun fetch(request: Request): Response {
        val since = request.url.queryParameter("since")?.toLongOrNull() ?: 0L
        val records = store.values
            .filter { it.receivedAt > since }
            .map { it.record }
        return request.respond(200, RecordsResponse(records, serverTime = clock()))
    }

    private fun Request.isAuthorised(): Boolean {
        val token = header(AuthInterceptor.HEADER_AUTHORIZATION)?.removePrefix("Bearer ")
        return token != null && token in issuedTokens
    }

    private inline fun <reified T> Request.parseBody(): T? {
        val buffer = Buffer()
        body?.writeTo(buffer) ?: return null
        return try {
            gson.fromJson(buffer.readUtf8(), T::class.java)
        } catch (e: JsonParseException) {
            null
        }
    }

    private fun Request.respond(code: Int, payload: Any): Response =
        Response.Builder()
            .request(this)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(messageFor(code))
            .body(gson.toJson(payload).toResponseBody(JSON))
            .build()

    private fun simulateLatency() {
        if (latencyMs.last <= 0L) return
        Thread.sleep(random.nextLong(latencyMs.first, latencyMs.last + 1))
    }

    private fun messageFor(code: Int) = when (code) {
        200 -> "OK"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        404 -> "Not Found"
        else -> "Server Error"
    }

    private data class StoredRecord(val record: RecordDto, val receivedAt: Long)

    private data class ErrorBody(val error: String)

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
