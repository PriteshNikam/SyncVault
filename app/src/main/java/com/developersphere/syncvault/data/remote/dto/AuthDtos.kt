package com.developersphere.syncvault.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DeviceRegistrationRequest(
    @SerializedName("device_id") val deviceId: String
)

data class TokenResponse(
    @SerializedName("token") val token: String
)
