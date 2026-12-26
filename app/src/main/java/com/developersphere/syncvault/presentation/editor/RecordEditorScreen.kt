package com.developersphere.syncvault.presentation.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developersphere.syncvault.R
import com.developersphere.syncvault.domain.usecase.SaveRecordUseCase
import com.developersphere.syncvault.ui.theme.SyncVaultTheme

@Composable
fun RecordEditorRoute(
    onClose: () -> Unit,
    viewModel: RecordEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isClosed) {
        if (uiState.isClosed) onClose()
    }

    RecordEditorScreen(
        uiState = uiState,
        onTitleChange = viewModel::onTitleChange,
        onBodyChange = viewModel::onBodyChange,
        onTagChange = viewModel::onTagChange,
        onSave = viewModel::onSave,
        onDelete = viewModel::onDelete,
        onBack = onClose,
        onMessageShown = viewModel::onMessageShown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordEditorScreen(
    uiState: RecordEditorUiState,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onTagChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    onMessageShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val message = uiState.messageRes?.let { stringResource(it) }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (uiState.isNewRecord) R.string.editor_new_title else R.string.editor_edit_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (!uiState.isNewRecord) {
                        IconButton(onClick = { showDeleteDialog = true }, enabled = uiState.canEdit) {
                            Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete))
                        }
                    }
                    TextButton(onClick = onSave, enabled = uiState.canEdit) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                uiState.loadErrorRes != null -> LoadError(
                    messageRes = uiState.loadErrorRes,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> EditorForm(
                    uiState = uiState,
                    onTitleChange = onTitleChange,
                    onBodyChange = onBodyChange,
                    onTagChange = onTagChange,
                    onSave = onSave
                )
            }
            if (uiState.isSaving) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.editor_delete_title)) },
            text = { Text(stringResource(R.string.editor_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun EditorForm(
    uiState: RecordEditorUiState,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onTagChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(dimensionResource(R.dimen.spacing_medium))
    ) {
        EditorTextField(
            value = uiState.title,
            onValueChange = onTitleChange,
            labelRes = R.string.editor_field_title,
            errorRes = uiState.titleError,
            maxLength = SaveRecordUseCase.MAX_TITLE_LENGTH,
            enabled = uiState.canEdit,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            )
        )
        EditorTextField(
            value = uiState.body,
            onValueChange = onBodyChange,
            labelRes = R.string.editor_field_body,
            errorRes = uiState.bodyError,
            maxLength = SaveRecordUseCase.MAX_BODY_LENGTH,
            enabled = uiState.canEdit,
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.heightIn(min = dimensionResource(R.dimen.body_field_min_height))
        )
        EditorTextField(
            value = uiState.tag,
            onValueChange = onTagChange,
            labelRes = R.string.editor_field_tag,
            errorRes = uiState.tagError,
            maxLength = SaveRecordUseCase.MAX_TAG_LENGTH,
            enabled = uiState.canEdit,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onImeDone = onSave
        )
        Text(
            text = stringResource(R.string.editor_encryption_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes labelRes: Int,
    @StringRes errorRes: Int?,
    maxLength: Int,
    enabled: Boolean,
    singleLine: Boolean,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    onImeDone: (() -> Unit)? = null
) {
    val errorText = errorRes?.let { stringResource(it) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        enabled = enabled,
        singleLine = singleLine,
        isError = errorText != null,
        keyboardOptions = keyboardOptions,
        keyboardActions = KeyboardActions(onDone = { onImeDone?.invoke() }),
        supportingText = {
            Text(
                text = errorText ?: stringResource(R.string.editor_char_count, value.length, maxLength),
                modifier = Modifier.fillMaxWidth(),
                textAlign = if (errorText != null) TextAlign.Start else TextAlign.End
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (errorText != null) error(errorText) }
    )
}

@Composable
private fun LoadError(
    @StringRes messageRes: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = modifier.padding(dimensionResource(R.dimen.spacing_xl))
    ) {
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecordEditorPreview() {
    SyncVaultTheme {
        RecordEditorScreen(
            uiState = RecordEditorUiState(
                title = "Wifi password",
                body = "",
                tag = "home",
                bodyError = R.string.error_body_required
            ),
            onTitleChange = {},
            onBodyChange = {},
            onTagChange = {},
            onSave = {},
            onDelete = {},
            onBack = {},
            onMessageShown = {}
        )
    }
}
