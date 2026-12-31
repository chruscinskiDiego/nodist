package com.nodist.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NodistDarkColorScheme = darkColorScheme(
    primary = NodistNavyAccent,
    onPrimary = NodistBackground,
    primaryContainer = NodistNavyDeep,
    onPrimaryContainer = NodistNavyOnContainer,
    secondary = NodistSilver,
    onSecondary = NodistBackground,
    secondaryContainer = NodistSurfaceVariant,
    onSecondaryContainer = NodistTextPrimary,
    error = NodistRedText,
    onError = NodistBackground,
    errorContainer = NodistRedContainer,
    onErrorContainer = NodistRedText,
    background = NodistBackground,
    onBackground = NodistTextPrimary,
    surface = NodistSurface,
    onSurface = NodistTextPrimary,
    surfaceVariant = NodistSurfaceVariant,
    onSurfaceVariant = NodistSilver,
    surfaceContainerLowest = NodistBlockerBackground,
    surfaceContainerLow = NodistSurface,
    surfaceContainer = NodistSurface,
    surfaceContainerHigh = NodistSurfaceVariant,
    surfaceContainerHighest = NodistSurfaceVariant,
    outline = NodistOutline,
    outlineVariant = NodistOutline
)

@Composable
fun NodistTheme(
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NodistDarkColorScheme,
        typography = NodistTypography,
        shapes = NodistShapes,
        content = content
    )
}
