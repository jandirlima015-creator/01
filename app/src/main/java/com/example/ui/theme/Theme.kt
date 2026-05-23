package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LuxuryBarberColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = CharcoalBackground,
    primaryContainer = GoldSecondary,
    onPrimaryContainer = PlatinumText,
    secondary = GoldSecondary,
    onSecondary = CharcoalBackground,
    tertiary = GoldTertiary,
    onTertiary = CharcoalBackground,
    background = CharcoalBackground,
    onBackground = PlatinumText,
    surface = CharcoalSurface,
    onSurface = PlatinumText,
    surfaceVariant = MutedSlate,
    onSurfaceVariant = SlateSubText,
    outline = GoldPrimary,
    error = RedCancel
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // We default to true to enforce the luxury dark barber styling
    dynamicColor: Boolean = false, // We disable dynamic color so our custom luxury theme is featured!
    content: @Composable () -> Unit
) {
    val colorScheme = LuxuryBarberColorScheme
    val view = LocalView.current
    
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = CharcoalBackground.toArgb()
            window.navigationBarColor = CharcoalBackground.toArgb()
            
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
