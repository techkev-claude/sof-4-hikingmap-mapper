package de.techkev.hikingmapmapper.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = TrailGreen,
    onPrimary = Color.White,
    primaryContainer = TrailGreenLight,
    onPrimaryContainer = Color.White,
    secondary = EarthBrown,
    background = Color(0xFFF5F5F5),
    surface = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = TrailGreenLight,
    onPrimary = Color.Black,
    primaryContainer = TrailGreenDark,
    secondary = EarthBrown,
)

@Composable
fun HikingMapMapperTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
