package com.developersphere.syncvault.data.local

// id + updatedAt of the copy that was sent, so newer local edits are never marked synced
data class RecordVersion(
    val id: String,
    val updatedAt: Long
)
