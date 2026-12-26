package com.developersphere.syncvault.presentation.records

import androidx.annotation.StringRes
import com.developersphere.syncvault.domain.model.RecordSummary
import com.developersphere.syncvault.domain.model.SyncState

data class RecordsUiState(
    val listState: RecordListState = RecordListState.Loading,
    val syncState: SyncState = SyncState(),
    @StringRes val messageRes: Int? = null
)

sealed interface RecordListState {
    data object Loading : RecordListState
    data object Empty : RecordListState
    data object Error : RecordListState
    data class Content(val records: List<RecordSummary>) : RecordListState
}
