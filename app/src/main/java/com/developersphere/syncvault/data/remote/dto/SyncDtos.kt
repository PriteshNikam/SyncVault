package com.developersphere.syncvault.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SyncRequest(
    @SerializedName("records") val records: List<RecordDto>
)

data class SyncResponse(
    @SerializedName("accepted") val accepted: List<RecordAckDto>?,
    @SerializedName("rejected") val rejected: List<RecordAckDto>?,
    @SerializedName("server_time") val serverTime: Long
)

data class RecordAckDto(
    @SerializedName("id") val id: String,
    @SerializedName("updated_at") val updatedAt: Long
)

data class RecordsResponse(
    @SerializedName("records") val records: List<RecordDto>?,
    @SerializedName("server_time") val serverTime: Long
)
