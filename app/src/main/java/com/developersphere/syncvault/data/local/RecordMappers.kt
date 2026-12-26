package com.developersphere.syncvault.data.local

import com.developersphere.syncvault.domain.model.RecordSummary
import com.developersphere.syncvault.domain.model.VaultRecord

fun RecordSummaryRow.toDomain() = RecordSummary(
    id = id,
    title = title,
    tag = tag,
    updatedAt = updatedAt,
    syncStatus = syncStatus
)

fun RecordEntity.toDomain(body: String) = VaultRecord(
    id = id,
    title = title,
    body = body,
    tag = tag,
    updatedAt = updatedAt,
    syncStatus = syncStatus
)

fun RecordEntity.toVersion() = RecordVersion(id = id, updatedAt = updatedAt)
