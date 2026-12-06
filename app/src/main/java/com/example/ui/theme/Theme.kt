package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CyberAlertColorScheme = darkColorScheme(
    primary = MatrixNeon,
    onPrimary = VoidBlack,
    primaryContainer = MatrixDim,
    onPrimaryContainer = MatrixNeon,
    secondary = CoinGold,
    onSecondary = VoidBlack,
    error = AlertCrimson,
    onError = TextPrimary,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = SurfaceObsidian,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberAlertColorScheme,
        typography = Typography,
        content = content
    )
}
