package com.developersphere.syncvault.presentation.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.usecase.ObserveSyncStateUseCase
import com.developersphere.syncvault.domain.usecase.SetPeriodicSyncUseCase
import com.developersphere.syncvault.domain.usecase.TriggerSyncUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SyncSettingsViewModel @Inject constructor(
    observeSyncState: ObserveSyncStateUseCase,
    private val setPeriodicSync: SetPeriodicSyncUseCase,
    private val triggerSync: TriggerSyncUseCase
) : ViewModel() {

    val syncState: StateFlow<SyncState> = observeSyncState()
        .catch { e ->
            Log.e(TAG, "Observing sync state failed", e)
            emit(SyncState())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SyncState())

    fun onPeriodicSyncToggled(enabled: Boolean) {
        viewModelScope.launch { setPeriodicSync(enabled) }
    }

    fun onSyncNow() = triggerSync()

    private companion object {
        const val TAG = "SyncSettingsViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
