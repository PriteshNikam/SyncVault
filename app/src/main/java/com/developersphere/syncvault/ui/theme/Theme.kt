package com.developersphere.syncvault.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import com.developersphere.syncvault.R

@Composable
fun SyncVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // brand colours by default, dynamic colour is opt-in on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> vaultColorScheme(darkTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// values-night overrides the same color names, so both schemes read from resources
@Composable
private fun vaultColorScheme(darkTheme: Boolean): ColorScheme {
    val primary = colorResource(R.color.brand_primary)
    val onPrimary = colorResource(R.color.brand_on_primary)
    val primaryContainer = colorResource(R.color.brand_primary_container)
    val onPrimaryContainer = colorResource(R.color.brand_on_primary_container)
    val secondary = colorResource(R.color.brand_secondary)
    val onSecondary = colorResource(R.color.brand_on_secondary)
    val background = colorResource(R.color.brand_background)
    val onBackground = colorResource(R.color.brand_on_background)
    val surface = colorResource(R.color.brand_surface)
    val onSurface = colorResource(R.color.brand_on_surface)
    val surfaceVariant = colorResource(R.color.brand_surface_variant)
    val onSurfaceVariant = colorResource(R.color.brand_on_surface_variant)
    val error = colorResource(R.color.brand_error)

    return if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            error = error
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            error = error
        )
    }
}
