package com.developersphere.syncvault.presentation.records

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.usecase.DeleteRecordUseCase
import com.developersphere.syncvault.domain.usecase.ObserveRecordsUseCase
import com.developersphere.syncvault.domain.usecase.ObserveSyncStateUseCase
import com.developersphere.syncvault.domain.usecase.TriggerSyncUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class RecordsViewModel @Inject constructor(
    private val observeRecords: ObserveRecordsUseCase,
    private val deleteRecord: DeleteRecordUseCase,
    private val triggerSync: TriggerSyncUseCase,
    observeSyncState: ObserveSyncStateUseCase
) : ViewModel() {

    private val reloadTrigger = MutableStateFlow(0)
    private val messageRes = MutableStateFlow<Int?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val listState = reloadTrigger.flatMapLatest {
        observeRecords()
            .map { records ->
                if (records.isEmpty()) RecordListState.Empty else RecordListState.Content(records)
            }
            .onStart<RecordListState> { emit(RecordListState.Loading) }
            .catch { e ->
                Log.e(TAG, "Observing records failed", e)
                emit(RecordListState.Error)
            }
    }

    private val syncState = observeSyncState()
        .catch { e ->
            Log.e(TAG, "Observing sync state failed", e)
            emit(SyncState())
        }

    val uiState: StateFlow<RecordsUiState> = combine(
        listState,
        syncState,
        messageRes
    ) { list, sync, message ->
        RecordsUiState(listState = list, syncState = sync, messageRes = message)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = RecordsUiState()
    )

    fun onRetry() {
        reloadTrigger.update { it + 1 }
    }

    fun onSyncNow() {
        triggerSync()
        messageRes.value = R.string.sync_requested
    }

    fun onDeleteRecord(id: String) {
        viewModelScope.launch {
            messageRes.value = try {
                deleteRecord(id)
                R.string.record_deleted
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deleting record failed", e)
                R.string.record_delete_failed
            }
        }
    }

    fun onMessageShown() {
        messageRes.value = null
    }

    private companion object {
        const val TAG = "RecordsViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
