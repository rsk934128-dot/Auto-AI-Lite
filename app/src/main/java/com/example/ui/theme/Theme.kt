package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AutoAiDarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = TextPrimary,
    secondary = EmeraldGlow,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonMagenta,
    onTertiary = TextPrimary,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = NeonCrimson,
    onError = ObsidianVoid
)

@Composable
fun AutoAiLiteTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AutoAiDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
