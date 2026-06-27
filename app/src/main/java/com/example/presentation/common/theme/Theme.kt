package com.example.presentation.common.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object IronClockColors {
    val BackgroundPrimary = Color(0xFF000000)
    val BackgroundCard = Color(0xFF0D0D0D)
    val BackgroundSurface = Color(0xFF1A1A1A)
    val TimerWhite = Color(0xFFFFFFFF)
    val TimerAmber = Color(0xFFFFB340)
    val TimerGreen = Color(0xFF4CAF7D)
    val TimerRed = Color(0xFFFF4444)
    val TimerPurple = Color(0xFFBB86FC)
    val TimerCyan = Color(0xFF00BCD4)
    val PrimaryAccent = Color(0xFFFF6B35)
    val SecondaryAccent = Color(0xFFFFB340)
    val OrbListening = Color(0xFF4CAF7D)
    val OrbIdle = Color(0xFF444444)
    val OrbError = Color(0xFFFF4444)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9E9E9E)
    val TextDisabled = Color(0xFF444444)
}

private val DarkColorScheme = darkColorScheme(
    primary = IronClockColors.PrimaryAccent,
    secondary = IronClockColors.SecondaryAccent,
    background = IronClockColors.BackgroundPrimary,
    surface = IronClockColors.BackgroundSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = IronClockColors.TextPrimary,
    onSurface = IronClockColors.TextPrimary,
)

@Composable
fun IronClockTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> DarkColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
