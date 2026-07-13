package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalMiloColors = staticCompositionLocalOf { MidnightPalette }

@Composable
fun MiloTheme(
    appTheme: AppTheme = AppTheme.MIDNIGHT,
    content: @Composable () -> Unit
) {
    val miloColors = getPalette(appTheme)
    
    val materialColorScheme = if (miloColors.isDark) {
        darkColorScheme(
            primary = miloColors.accent,
            onPrimary = miloColors.onAccent,
            background = miloColors.bgStart,
            surface = miloColors.surface,
            onSurface = miloColors.textPrimary,
            onSurfaceVariant = miloColors.textSecondary,
            outline = miloColors.outline,
            error = miloColors.error,
            surfaceTint = Color.Transparent
        )
    } else {
        lightColorScheme(
            primary = miloColors.accent,
            onPrimary = miloColors.onAccent,
            background = miloColors.bgStart,
            surface = miloColors.surface,
            onSurface = miloColors.textPrimary,
            onSurfaceVariant = miloColors.textSecondary,
            outline = miloColors.outline,
            error = miloColors.error,
            surfaceTint = Color.Transparent
        )
    }

    CompositionLocalProvider(LocalMiloColors provides miloColors) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = Typography,
            content = content
        )
    }
}
