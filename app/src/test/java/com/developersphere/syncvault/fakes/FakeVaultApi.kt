package com.developersphere.syncvault.fakes

import com.developersphere.syncvault.data.remote.VaultApi
import com.developersphere.syncvault.data.remote.dto.DeviceRegistrationRequest
import com.developersphere.syncvault.data.remote.dto.RecordAckDto
import com.developersphere.syncvault.data.remote.dto.RecordDto
import com.developersphere.syncvault.data.remote.dto.RecordsResponse
import com.developersphere.syncvault.data.remote.dto.SyncRequest
import com.developersphere.syncvault.data.remote.dto.SyncResponse
import com.developersphere.syncvault.data.remote.dto.TokenResponse

class FakeVaultApi : VaultApi {

    var pushError: Exception? = null
    var rejectIds: Set<String> = emptySet()
    var remoteRecords: List<RecordDto> = emptyList()
    var serverTime = 1_000L
    var onPush: (() -> Unit)? = null

    val pushedRequests = mutableListOf<SyncRequest>()
    var registerCalls = 0
        private set

    override suspend fun registerDevice(request: DeviceRegistrationRequest): TokenResponse {
        registerCalls++
        return TokenResponse("token-$registerCalls")
    }

    override suspend fun pushRecords(request: SyncRequest): SyncResponse {
        pushError?.let { throw it }
        pushedRequests += request
        onPush?.invoke()
        val (rejected, accepted) = request.records.partition { it.id in rejectIds }
        return SyncResponse(
            accepted = accepted.map { RecordAckDto(it.id, it.updatedAt) },
            rejected = rejected.map { RecordAckDto(it.id, it.updatedAt) },
            serverTime = serverTime
        )
    }

    override suspend fun fetchRecords(since: Long): RecordsResponse =
        RecordsResponse(records = remoteRecords, serverTime = serverTime)
}
