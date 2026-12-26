package com.developersphere.syncvault.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.developersphere.syncvault.presentation.editor.RecordEditorRoute
import com.developersphere.syncvault.presentation.records.RecordsRoute
import com.developersphere.syncvault.presentation.settings.SyncSettingsRoute

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Records) {
        composable<Screen.Records> {
            RecordsRoute(
                onAddRecord = dropUnlessResumed { navController.navigate(Screen.RecordEditor()) },
                onOpenRecord = { id ->
                    // dropUnlessResumed can't take an argument, so check the state by hand
                    if (navController.currentDestination?.hasRoute<Screen.Records>() == true) {
                        navController.navigate(Screen.RecordEditor(recordId = id))
                    }
                },
                onOpenSettings = dropUnlessResumed { navController.navigate(Screen.SyncSettings) }
            )
        }

        composable<Screen.RecordEditor> {
            RecordEditorRoute(
                onClose = dropUnlessResumed { navController.popBackStack() }
            )
        }

        composable<Screen.SyncSettings> {
            SyncSettingsRoute(
                onBack = dropUnlessResumed { navController.popBackStack() }
            )
        }
    }
}
