package com.developersphere.syncvault.presentation.records

import com.developersphere.syncvault.MainDispatcherRule
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.model.SyncState
import com.developersphere.syncvault.domain.model.SyncStatus
import com.developersphere.syncvault.domain.model.VaultRecord
import com.developersphere.syncvault.domain.usecase.DeleteRecordUseCase
import com.developersphere.syncvault.domain.usecase.ObserveRecordsUseCase
import com.developersphere.syncvault.domain.usecase.ObserveSyncStateUseCase
import com.developersphere.syncvault.domain.usecase.TriggerSyncUseCase
import com.developersphere.syncvault.fakes.FakeRecordRepository
import com.developersphere.syncvault.fakes.FakeSyncScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecordsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRecordRepository()
    private val scheduler = FakeSyncScheduler()

    private fun createViewModel() = RecordsViewModel(
        observeRecords = ObserveRecordsUseCase(repository),
        deleteRecord = DeleteRecordUseCase(repository),
        triggerSync = TriggerSyncUseCase(scheduler),
        observeSyncState = ObserveSyncStateUseCase(scheduler)
    )

    // stateIn uses WhileSubscribed, so keep a collector alive like the UI would
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.subscribe(viewModel: RecordsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    }

    @Test
    fun `starts in loading state`() {
        assertEquals(RecordListState.Loading, createViewModel().uiState.value.listState)
    }

    @Test
    fun `empty repository shows empty state`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(RecordListState.Empty, viewModel.uiState.value.listState)
    }

    @Test
    fun `records are shown as content`() = runTest {
        repository.setRecords(record("1"), record("2"))
        val viewModel = createViewModel()
        subscribe(viewModel)

        val listState = viewModel.uiState.value.listState
        assertTrue(listState is RecordListState.Content)
        assertEquals(2, (listState as RecordListState.Content).records.size)
    }

    @Test
    fun `observe failure shows error and retry recovers`() = runTest {
        repository.observeError = IllegalStateException("db closed")
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertEquals(RecordListState.Error, viewModel.uiState.value.listState)

        repository.observeError = null
        viewModel.onRetry()

        assertEquals(RecordListState.Empty, viewModel.uiState.value.listState)
    }

    @Test
    fun `sync state is exposed`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        scheduler.state.value = SyncState(isSyncing = true)

        assertTrue(viewModel.uiState.value.syncState.isSyncing)
    }

    @Test
    fun `sync now triggers scheduler and shows message`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onSyncNow()

        assertEquals(1, scheduler.syncNowCalls)
        assertEquals(R.string.sync_requested, viewModel.uiState.value.messageRes)
    }

    @Test
    fun `delete removes record and shows confirmation`() = runTest {
        repository.setRecords(record("1"))
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onDeleteRecord("1")

        assertEquals(RecordListState.Empty, viewModel.uiState.value.listState)
        assertEquals(R.string.record_deleted, viewModel.uiState.value.messageRes)
    }

    @Test
    fun `delete failure shows error message`() = runTest {
        repository.setRecords(record("1"))
        repository.deleteError = IllegalStateException("boom")
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onDeleteRecord("1")

        assertEquals(R.string.record_delete_failed, viewModel.uiState.value.messageRes)
    }

    @Test
    fun `message is cleared once shown`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        viewModel.onSyncNow()

        viewModel.onMessageShown()

        assertNull(viewModel.uiState.value.messageRes)
    }

    private fun record(id: String) = VaultRecord(id, "title-$id", "body", "tag", 0L, SyncStatus.PENDING)
}
