package com.mrx7014.aivo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.mrx7014.aivo.core.preferences.ThemeMode

val LocalUncensoredMode = staticCompositionLocalOf { false }

@Composable
fun AivoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    uncensoredMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val context = LocalContext.current
    val baseScheme = when {
        uncensoredMode -> AivoDarkwebColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> AivoDarkColorScheme
        else -> AivoLightColorScheme
    }

    val colorScheme = if (!uncensoredMode && themeMode == ThemeMode.AMOLED) {
        baseScheme.toAmoled()
    } else {
        baseScheme
    }

    CompositionLocalProvider(LocalUncensoredMode provides uncensoredMode) {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = if (uncensoredMode) AivoDarkwebShapes else AivoShapes,
            typography = if (uncensoredMode) AivoDarkwebTypography else AivoTypography,
            content = content
        )
    }
}
