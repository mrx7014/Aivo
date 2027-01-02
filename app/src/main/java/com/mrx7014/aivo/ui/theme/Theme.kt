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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.mrx7014.aivo.core.preferences.AppColorPalette
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.ui.components.LocalReduceMotion
import com.mrx7014.aivo.ui.components.rememberReduceMotion

val LocalUncensoredMode = staticCompositionLocalOf { false }
val LocalAmoledMode = staticCompositionLocalOf { false }

@Composable
fun AivoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    colorPalette: AppColorPalette = AppColorPalette.TEAL,
    uncensoredMode: Boolean = false,
    fontScale: Float = 1.0f,
    dpiScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = !uncensoredMode && themeMode == ThemeMode.AMOLED

    val context = LocalContext.current
    val baseScheme = when {
        uncensoredMode -> AivoDarkwebColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> aivoColorSchemeFor(colorPalette, useDark)
    }

    val colorScheme = if (isAmoled) {
        baseScheme.toAmoled()
    } else {
        baseScheme
    }

    val configuration = LocalConfiguration.current
    val layoutDirection = LocalLayoutDirection.current
    val primaryLanguage = configuration.locales.takeIf { !it.isEmpty }?.get(0)?.language.orEmpty()
    val isArabic = primaryLanguage.equals("ar", ignoreCase = true) || layoutDirection == LayoutDirection.Rtl
    val typography = selectAivoTypography(
        uncensoredMode = uncensoredMode,
        isArabicLocale = isArabic
    )

    val reduceMotion = rememberReduceMotion()
    val baseDensity = LocalDensity.current
    val customDensity = Density(
        density = (baseDensity.density * dpiScale).coerceIn(1.0f, 6.0f),
        fontScale = (baseDensity.fontScale * fontScale).coerceIn(0.65f, 2.0f)
    )

    CompositionLocalProvider(
        LocalUncensoredMode provides uncensoredMode,
        LocalAmoledMode provides isAmoled,
        LocalReduceMotion provides reduceMotion,
        LocalDensity provides customDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = if (uncensoredMode) AivoDarkwebShapes else AivoShapes,
            typography = typography,
            content = content
        )
    }
}
