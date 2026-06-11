package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkBackground,
    secondary = SoftParchment,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    error = DeepRecordingRed,
    onError = DarkTextPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = WalnutBrown,
    onPrimary = WarmOffWhite,
    secondary = AgedParchment,
    onSecondary = NearBlackWarm,
    background = WarmOffWhite,
    onBackground = NearBlackWarm,
    surface = AgedParchment,
    onSurface = NearBlackWarm,
    error = DeepRecordingRed,
    onError = WarmOffWhite
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
