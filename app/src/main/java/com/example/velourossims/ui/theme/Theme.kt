package com.example.velourossims.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = GoldInk,
    tertiary = Gold,
    background = DarkBackground,
    onBackground = LightInk,
    surface = DarkBackground,
    onSurface = LightInk,
    surfaceContainer = DarkCard,
    onSurfaceVariant = MutedLightInk,
    secondaryContainer = DarkControl,
    onSecondaryContainer = LightInk,
    outlineVariant = DarkBorder,
)

private val LightColorScheme = lightColorScheme(
    primary = Slate,
    onPrimary = Cream,
    tertiary = SlateInk,
    background = Beige,
    onBackground = WarmBlack,
    surface = Beige,
    onSurface = WarmBlack,
    surfaceContainer = Ivory,
    onSurfaceVariant = WarmGrey,
    secondaryContainer = LightControl,
    onSecondaryContainer = LightControlInk,
    outlineVariant = LightBorder,
)

@Composable
fun VelourossIMSTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
