package com.widgetstudio.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.widgetstudio.app.data.ThemePrefs

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp)
)

/** mode: 0 system, 1 light, 2 dark, 3 AMOLED black. Accent is user-chosen in the theme editor. */
@Composable
fun AppTheme(prefs: ThemePrefs, content: @Composable () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    val dark = when (prefs.mode) { 1 -> false; 2, 3 -> true; else -> sysDark }
    val accent = Color(prefs.accent)
    val onAccent = if (accent.luminance() > 0.5f) Color.Black else Color.White

    val scheme = if (dark) {
        val base = darkColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.28f).compositeOver(Color(0xFF16161A)), onPrimaryContainer = Color.White,
            secondary = accent, tertiary = accent
        )
        if (prefs.mode == 3) base.copy(
            background = Color.Black, surface = Color.Black, surfaceVariant = Color(0xFF1A1A1D),
            surfaceContainer = Color(0xFF111113), surfaceContainerLow = Color(0xFF0A0A0B),
            surfaceContainerHigh = Color(0xFF18181B), surfaceContainerHighest = Color(0xFF212125)
        ) else base
    } else {
        lightColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.18f).compositeOver(Color.White), onPrimaryContainer = Color(0xFF1B1B1F),
            secondary = accent, tertiary = accent
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val w = (view.context as? Activity)?.window
            if (w != null) {
                val c = WindowCompat.getInsetsController(w, view)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}
