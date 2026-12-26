package com.developersphere.syncvault.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {

    @Serializable
    data object Records : Screen()

    @Serializable
    data class RecordEditor(val recordId: String? = null) : Screen()

    @Serializable
    data object SyncSettings : Screen()
}
