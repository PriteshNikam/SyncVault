package com.developersphere.syncvault.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RecordDto(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("body") val body: String,
    @SerializedName("tag") val tag: String,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("deleted") val deleted: Boolean
)
