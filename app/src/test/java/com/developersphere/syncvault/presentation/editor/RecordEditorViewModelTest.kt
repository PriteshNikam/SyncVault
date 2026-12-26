package com.developersphere.syncvault.presentation.editor

import androidx.lifecycle.SavedStateHandle
import com.developersphere.syncvault.MainDispatcherRule
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.domain.model.VaultRecord
import com.developersphere.syncvault.domain.usecase.DeleteRecordUseCase
import com.developersphere.syncvault.domain.usecase.GetRecordUseCase
import com.developersphere.syncvault.domain.usecase.SaveRecordUseCase
import com.developersphere.syncvault.fakes.FakeRecordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecordEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRecordRepository()

    private fun createViewModel(recordId: String? = null) = RecordEditorViewModel(
        savedStateHandle = SavedStateHandle(mapOf(RecordEditorViewModel.ARG_RECORD_ID to recordId)),
        getRecord = GetRecordUseCase(repository),
        saveRecord = SaveRecordUseCase(repository),
        deleteRecord = DeleteRecordUseCase(repository)
    )

    @Test
    fun `new record starts empty and editable`() {
        val state = createViewModel().uiState.value

        assertTrue(state.isNewRecord)
        assertTrue(state.canEdit)
        assertEquals("", state.title)
    }

    @Test
    fun `existing record is loaded into the form`() {
        repository.setRecords(VaultRecord("1", "Bank", "1234", "finance", 0L, SyncStatus.SYNCED))

        val state = createViewModel("1").uiState.value

        assertFalse(state.isNewRecord)
        assertFalse(state.isLoading)
        assertEquals("Bank", state.title)
        assertEquals("1234", state.body)
        assertEquals("finance", state.tag)
    }

    @Test
    fun `missing record shows not found`() {
        val state = createViewModel("ghost").uiState.value

        assertEquals(R.string.editor_not_found, state.loadErrorRes)
        assertFalse(state.canEdit)
    }

    @Test
    fun `blank fields show validation errors and nothing is saved`() {
        val viewModel = createViewModel()

        viewModel.onSave()

        val state = viewModel.uiState.value
        assertEquals(R.string.error_title_required, state.titleError)
        assertEquals(R.string.error_body_required, state.bodyError)
        assertFalse(state.isClosed)
        assertTrue(repository.savedRecords.isEmpty())
    }

    @Test
    fun `typing clears the field error`() {
        val viewModel = createViewModel()
        viewModel.onSave()

        viewModel.onTitleChange("W")

        assertNull(viewModel.uiState.value.titleError)
        assertEquals(R.string.error_body_required, viewModel.uiState.value.bodyError)
    }

    @Test
    fun `valid input is saved and closes the editor`() {
        val viewModel = createViewModel()
        viewModel.onTitleChange("  Wifi  ")
        viewModel.onBodyChange("hunter2")
        viewModel.onTagChange("Home")

        viewModel.onSave()

        assertTrue(viewModel.uiState.value.isClosed)
        val saved = repository.savedRecords.single()
        assertEquals("Wifi", saved.title)
        assertEquals("home", saved.tag)
    }

    @Test
    fun `save failure keeps the draft and shows a message`() {
        repository.saveError = IllegalStateException("disk full")
        val viewModel = createViewModel()
        viewModel.onTitleChange("Wifi")
        viewModel.onBodyChange("hunter2")

        viewModel.onSave()

        val state = viewModel.uiState.value
        assertFalse(state.isClosed)
        assertFalse(state.isSaving)
        assertEquals("hunter2", state.body)
        assertEquals(R.string.editor_save_failed, state.messageRes)
    }

    @Test
    fun `delete closes the editor`() {
        repository.setRecords(VaultRecord("1", "Bank", "1234", "", 0L, SyncStatus.SYNCED))
        val viewModel = createViewModel("1")

        viewModel.onDelete()

        assertTrue(viewModel.uiState.value.isClosed)
    }
}
