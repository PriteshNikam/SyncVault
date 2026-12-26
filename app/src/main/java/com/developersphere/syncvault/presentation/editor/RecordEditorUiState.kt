package com.developersphere.syncvault.presentation.editor

import androidx.annotation.StringRes

data class RecordEditorUiState(
    val isNewRecord: Boolean = true,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val title: String = "",
    val body: String = "",
    val tag: String = "",
    @StringRes val titleError: Int? = null,
    @StringRes val bodyError: Int? = null,
    @StringRes val tagError: Int? = null,
    @StringRes val messageRes: Int? = null,
    @StringRes val loadErrorRes: Int? = null,
    val isClosed: Boolean = false
) {
    val canEdit: Boolean get() = !isLoading && !isSaving && loadErrorRes == null
}
