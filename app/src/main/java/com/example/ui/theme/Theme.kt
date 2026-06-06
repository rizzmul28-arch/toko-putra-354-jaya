package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    secondary = EmeraldDarkSecondary,
    tertiary = GoldDarkAccent,
    background = DeepObsidianBackground,
    surface = ForestSlateSurface,
    onPrimary = DeepObsidianBackground,
    onSecondary = DeepObsidianBackground,
    onTertiary = DeepObsidianBackground,
    onBackground = SoftBoneText,
    onSurface = SoftBoneText,
    error = DangerRed
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    secondary = EmeraldSecondary,
    tertiary = GoldLeaf,
    background = WarmPageBackground,
    surface = WarmPageSurface,
    onPrimary = WarmPageBackground,
    onSecondary = WarmPageBackground,
    onTertiary = WarmPageBackground,
    onBackground = DeepCharcoalText,
    onSurface = DeepCharcoalText,
    error = DangerRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // We force our beautiful Islamic bookstore custom green theme for identity
    dynamicColor: Boolean = false, 
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
