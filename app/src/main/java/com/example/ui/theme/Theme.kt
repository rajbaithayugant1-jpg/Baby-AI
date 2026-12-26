package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JarvisDarkColorScheme = darkColorScheme(
    primary = JarvisPrimary,
    secondary = JarvisSecondary,
    tertiary = JarvisAccent,
    background = JarvisBackground,
    surface = JarvisSurface,
    surfaceVariant = JarvisSurfaceVariant,
    onPrimary = JarvisBackground,
    onSecondary = JarvisBackground,
    onBackground = JarvisTextPrimary,
    onSurface = JarvisTextPrimary,
    onSurfaceVariant = JarvisTextSecondary,
    error = JarvisError
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // BABY AI is permanently dark futuristic sci-fi theme
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisDarkColorScheme,
        typography = Typography,
        content = content
    )
}
