package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KhaufColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = Color.White,
    secondary = BrightRed,
    onSecondary = Color.White,
    background = DarkBlack,
    onBackground = TextWhite,
    surface = SlateGray,
    onSurface = TextWhite,
    surfaceVariant = DeepCrimson,
    onSurfaceVariant = TextWhite,
    outline = BorderDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme for cinematic horror immersion
    dynamicColor: Boolean = false, // Disable dynamic colors to keep horror styling intact
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KhaufColorScheme,
        typography = Typography,
        content = content
    )
}
