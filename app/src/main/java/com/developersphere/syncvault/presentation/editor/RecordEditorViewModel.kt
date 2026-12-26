package com.developersphere.syncvault.presentation.editor

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.RecordInputError
import com.developersphere.syncvault.domain.usecase.DeleteRecordUseCase
import com.developersphere.syncvault.domain.usecase.GetRecordUseCase
import com.developersphere.syncvault.domain.usecase.SaveRecordResult
import com.developersphere.syncvault.domain.usecase.SaveRecordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

// The draft lives only in memory on purpose, secrets shouldn't end up in the saved state bundle.
@HiltViewModel
class RecordEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getRecord: GetRecordUseCase,
    private val saveRecord: SaveRecordUseCase,
    private val deleteRecord: DeleteRecordUseCase
) : ViewModel() {

    private val recordId: String? = savedStateHandle[ARG_RECORD_ID]

    private val _uiState = MutableStateFlow(
        RecordEditorUiState(isNewRecord = recordId == null, isLoading = recordId != null)
    )
    val uiState: StateFlow<RecordEditorUiState> = _uiState.asStateFlow()

    init {
        recordId?.let(::loadRecord)
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null) }
    }

    fun onBodyChange(value: String) {
        _uiState.update { it.copy(body = value, bodyError = null) }
    }

    fun onTagChange(value: String) {
        _uiState.update { it.copy(tag = value, tagError = null) }
    }

    fun onSave() {
        val current = _uiState.value
        if (!current.canEdit) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                when (val result = saveRecord(recordId, current.title, current.body, current.tag)) {
                    is SaveRecordResult.Success -> _uiState.update { it.copy(isSaving = false, isClosed = true) }
                    is SaveRecordResult.Invalid -> _uiState.update { it.withErrors(result.errors) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Saving record failed", e)
                _uiState.update { it.copy(isSaving = false, messageRes = R.string.editor_save_failed) }
            }
        }
    }

    fun onDelete() {
        val id = recordId ?: return
        if (!_uiState.value.canEdit) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                deleteRecord(id)
                _uiState.update { it.copy(isSaving = false, isClosed = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deleting record failed", e)
                _uiState.update { it.copy(isSaving = false, messageRes = R.string.record_delete_failed) }
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(messageRes = null) }
    }

    private fun loadRecord(id: String) {
        viewModelScope.launch {
            try {
                val record = getRecord(id)
                _uiState.update { state ->
                    if (record == null) {
                        state.copy(isLoading = false, loadErrorRes = R.string.editor_not_found)
                    } else {
                        state.copy(
                            isLoading = false,
                            title = record.title,
                            body = record.body,
                            tag = record.tag
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Loading record failed", e)
                _uiState.update { it.copy(isLoading = false, loadErrorRes = R.string.editor_load_failed) }
            }
        }
    }

    private fun RecordEditorUiState.withErrors(errors: Set<RecordInputError>) = copy(
        isSaving = false,
        titleError = when {
            RecordInputError.TITLE_REQUIRED in errors -> R.string.error_title_required
            RecordInputError.TITLE_TOO_LONG in errors -> R.string.error_title_too_long
            else -> null
        },
        bodyError = when {
            RecordInputError.BODY_REQUIRED in errors -> R.string.error_body_required
            RecordInputError.BODY_TOO_LONG in errors -> R.string.error_body_too_long
            else -> null
        },
        tagError = if (RecordInputError.TAG_TOO_LONG in errors) R.string.error_tag_too_long else null
    )

    companion object {
        // must match the property name in Screen.RecordEditor
        const val ARG_RECORD_ID = "recordId"
        private const val TAG = "RecordEditorViewModel"
    }
}
