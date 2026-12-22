package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VaultDarkColorScheme = darkColorScheme(
    primary = VaultCyan,
    onPrimary = VaultOnCyan,
    primaryContainer = VaultCyanContainer,
    onPrimaryContainer = VaultCyan,
    secondary = VaultEmerald,
    onSecondary = VaultOnCyan,
    secondaryContainer = VaultEmeraldContainer,
    onSecondaryContainer = VaultEmerald,
    tertiary = VaultAmber,
    onTertiary = VaultOnCyan,
    tertiaryContainer = VaultAmberContainer,
    onTertiaryContainer = VaultAmber,
    background = VaultObsidian,
    onBackground = VaultTextPrimary,
    surface = VaultObsidian,
    onSurface = VaultTextPrimary,
    surfaceVariant = VaultGraphite,
    onSurfaceVariant = VaultTextSecondary,
    surfaceContainerLowest = VaultObsidian,
    surfaceContainerLow = VaultSlate,
    surfaceContainer = VaultSlate,
    surfaceContainerHigh = VaultGraphite,
    surfaceContainerHighest = VaultElevated,
    outline = VaultRimBright,
    outlineVariant = VaultRim,
    error = VaultCrimson,
    onError = VaultObsidian,
    errorContainer = VaultCrimsonContainer,
    onErrorContainer = VaultCrimson
)

val VaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DualVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VaultDarkColorScheme,
        typography = VaultTypography,
        shapes = VaultShapes,
        content = content
    )
}
