package com.developersphere.syncvault.data.remote

import com.developersphere.syncvault.data.remote.dto.DeviceRegistrationRequest
import com.developersphere.syncvault.data.remote.dto.RecordsResponse
import com.developersphere.syncvault.data.remote.dto.SyncRequest
import com.developersphere.syncvault.data.remote.dto.SyncResponse
import com.developersphere.syncvault.data.remote.dto.TokenResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface VaultApi {

    @POST("auth/device")
    suspend fun registerDevice(@Body request: DeviceRegistrationRequest): TokenResponse

    @POST("records/sync")
    suspend fun pushRecords(@Body request: SyncRequest): SyncResponse

    @GET("records")
    suspend fun fetchRecords(@Query("since") since: Long): RecordsResponse

    companion object {
        const val BASE_URL = "https://api.syncvault.mock/"
    }
}
