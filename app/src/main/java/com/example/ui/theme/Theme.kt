package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CosmicScheme = darkColorScheme(
    primary = CosmosPrimary,
    onPrimary = Color.White,
    primaryContainer = CosmosSurface,
    onPrimaryContainer = CosmosTextSecondary,
    secondary = CosmosPrimaryLight,
    onSecondary = Color.White,
    background = CosmosBackground,
    onBackground = CosmosTextPrimary,
    surface = CosmosSurface,
    onSurface = CosmosTextPrimary,
    surfaceVariant = CosmosSurfaceVariant,
    onSurfaceVariant = CosmosTextSecondary,
    outline = CosmosSurfaceVariant,
    error = Color(0xFFCF6679)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Enforce our custom theme for cohesive styling
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CosmicScheme, // Use consistent rich dark theme
        typography = Typography,
        content = content
    )
}
