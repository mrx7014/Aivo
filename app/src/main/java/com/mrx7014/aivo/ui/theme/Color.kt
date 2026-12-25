package com.mrx7014.aivo.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Calm, expressive teal-slate tonal palette for Aivo
val AivoPrimaryLight = Color(0xFF006A64)
val AivoOnPrimaryLight = Color(0xFFFFFFFF)
val AivoPrimaryContainerLight = Color(0xFF9DF2EA)
val AivoOnPrimaryContainerLight = Color(0xFF00504B)

val AivoSecondaryLight = Color(0xFF4A6360)
val AivoOnSecondaryLight = Color(0xFFFFFFFF)
val AivoSecondaryContainerLight = Color(0xFFCCE8E4)
val AivoOnSecondaryContainerLight = Color(0xFF334B49)

val AivoTertiaryLight = Color(0xFF47607A)
val AivoOnTertiaryLight = Color(0xFFFFFFFF)
val AivoTertiaryContainerLight = Color(0xFFCFE5FF)
val AivoOnTertiaryContainerLight = Color(0xFF2F4961)

val AivoErrorLight = Color(0xFFBA1A1A)
val AivoOnErrorLight = Color(0xFFFFFFFF)
val AivoErrorContainerLight = Color(0xFFFFDAD6)
val AivoOnErrorContainerLight = Color(0xFF93000A)

val AivoBackgroundLight = Color(0xFFF5FAF9)
val AivoOnBackgroundLight = Color(0xFF171D1C)
val AivoSurfaceLight = Color(0xFFF5FAF9)
val AivoOnSurfaceLight = Color(0xFF171D1C)
val AivoSurfaceVariantLight = Color(0xFFDAE5E2)
val AivoOnSurfaceVariantLight = Color(0xFF3F4947)
val AivoOutlineLight = Color(0xFF6F7977)
val AivoOutlineVariantLight = Color(0xFFBEC9C6)

val AivoPrimaryDark = Color(0xFF80D5CD)
val AivoOnPrimaryDark = Color(0xFF003734)
val AivoPrimaryContainerDark = Color(0xFF00504B)
val AivoOnPrimaryContainerDark = Color(0xFF9DF2EA)

val AivoSecondaryDark = Color(0xFFB1CCC8)
val AivoOnSecondaryDark = Color(0xFF1C3532)
val AivoSecondaryContainerDark = Color(0xFF334B49)
val AivoOnSecondaryContainerDark = Color(0xFFCCE8E4)

val AivoTertiaryDark = Color(0xFFB0C9E6)
val AivoOnTertiaryDark = Color(0xFF183249)
val AivoTertiaryContainerDark = Color(0xFF2F4961)
val AivoOnTertiaryContainerDark = Color(0xFFCFE5FF)

val AivoErrorDark = Color(0xFFFFB4AB)
val AivoOnErrorDark = Color(0xFF690005)
val AivoErrorContainerDark = Color(0xFF93000A)
val AivoOnErrorContainerDark = Color(0xFFFFDAD6)

val AivoBackgroundDark = Color(0xFF0F1514)
val AivoOnBackgroundDark = Color(0xFFDFE4E2)
val AivoSurfaceDark = Color(0xFF0F1514)
val AivoOnSurfaceDark = Color(0xFFDFE4E2)
val AivoSurfaceVariantDark = Color(0xFF3F4947)
val AivoOnSurfaceVariantDark = Color(0xFFBEC9C6)
val AivoOutlineDark = Color(0xFF899391)
val AivoOutlineVariantDark = Color(0xFF3F4947)

val AivoLightColorScheme = lightColorScheme(
    primary = AivoPrimaryLight,
    onPrimary = AivoOnPrimaryLight,
    primaryContainer = AivoPrimaryContainerLight,
    onPrimaryContainer = AivoOnPrimaryContainerLight,
    secondary = AivoSecondaryLight,
    onSecondary = AivoOnSecondaryLight,
    secondaryContainer = AivoSecondaryContainerLight,
    onSecondaryContainer = AivoOnSecondaryContainerLight,
    tertiary = AivoTertiaryLight,
    onTertiary = AivoOnTertiaryLight,
    tertiaryContainer = AivoTertiaryContainerLight,
    onTertiaryContainer = AivoOnTertiaryContainerLight,
    error = AivoErrorLight,
    onError = AivoOnErrorLight,
    errorContainer = AivoErrorContainerLight,
    onErrorContainer = AivoOnErrorContainerLight,
    background = AivoBackgroundLight,
    onBackground = AivoOnBackgroundLight,
    surface = AivoSurfaceLight,
    onSurface = AivoOnSurfaceLight,
    surfaceVariant = AivoSurfaceVariantLight,
    onSurfaceVariant = AivoOnSurfaceVariantLight,
    outline = AivoOutlineLight,
    outlineVariant = AivoOutlineVariantLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5F3),
    surfaceContainer = Color(0xFFE9EFED),
    surfaceContainerHigh = Color(0xFFE3E9E7),
    surfaceContainerHighest = Color(0xFFDEE4E2)
)

val AivoDarkColorScheme = darkColorScheme(
    primary = AivoPrimaryDark,
    onPrimary = AivoOnPrimaryDark,
    primaryContainer = AivoPrimaryContainerDark,
    onPrimaryContainer = AivoOnPrimaryContainerDark,
    secondary = AivoSecondaryDark,
    onSecondary = AivoOnSecondaryDark,
    secondaryContainer = AivoSecondaryContainerDark,
    onSecondaryContainer = AivoOnSecondaryContainerDark,
    tertiary = AivoTertiaryDark,
    onTertiary = AivoOnTertiaryDark,
    tertiaryContainer = AivoTertiaryContainerDark,
    onTertiaryContainer = AivoOnTertiaryContainerDark,
    error = AivoErrorDark,
    onError = AivoOnErrorDark,
    errorContainer = AivoErrorContainerDark,
    onErrorContainer = AivoOnErrorContainerDark,
    background = AivoBackgroundDark,
    onBackground = AivoOnBackgroundDark,
    surface = AivoSurfaceDark,
    onSurface = AivoOnSurfaceDark,
    surfaceVariant = AivoSurfaceVariantDark,
    onSurfaceVariant = AivoOnSurfaceVariantDark,
    outline = AivoOutlineDark,
    outlineVariant = AivoOutlineVariantDark,
    surfaceContainerLowest = Color(0xFF0A0F0F),
    surfaceContainerLow = Color(0xFF171D1C),
    surfaceContainer = Color(0xFF1B2120),
    surfaceContainerHigh = Color(0xFF252B2A),
    surfaceContainerHighest = Color(0xFF303635)
)

fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0E0E),
    surfaceContainer = Color(0xFF111616),
    surfaceContainerHigh = Color(0xFF181F1E),
    surfaceContainerHighest = Color(0xFF212A29)
)

// Crimson darkweb terminal palette for Uncensored Mode
val DarkwebCrimson = Color(0xFFFF2A3C)
val DarkwebCrimsonBright = Color(0xFFFF5263)
val DarkwebCrimsonDim = Color(0xFFB31222)
val DarkwebBlood = Color(0xFF4A040C)
val DarkwebObsidian = Color(0xFF040001)
val DarkwebSurfaceLow = Color(0xFF0E0204)
val DarkwebSurface = Color(0xFF150306)
val DarkwebSurfaceHigh = Color(0xFF1F0509)
val DarkwebSurfaceHighest = Color(0xFF2B080E)
val DarkwebBorder = Color(0xFF7A1220)
val DarkwebBorderSubtle = Color(0xFF3E0A11)
val DarkwebTextPrimary = Color(0xFFFFEAEC)
val DarkwebTextMuted = Color(0xFFC27F88)

val AivoDarkwebColorScheme = darkColorScheme(
    primary = DarkwebCrimson,
    onPrimary = Color(0xFF1A0003),
    primaryContainer = DarkwebBlood,
    onPrimaryContainer = Color(0xFFFFD9DD),
    secondary = DarkwebCrimsonBright,
    onSecondary = Color(0xFF220004),
    secondaryContainer = Color(0xFF3A060D),
    onSecondaryContainer = Color(0xFFFFC2C8),
    tertiary = Color(0xFFFF8A65),
    onTertiary = Color(0xFF260800),
    tertiaryContainer = Color(0xFF3E1007),
    onTertiaryContainer = Color(0xFFFFDBD0),
    error = Color(0xFFFF5449),
    onError = Color(0xFF260000),
    errorContainer = Color(0xFF5C0A0A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DarkwebObsidian,
    onBackground = DarkwebTextPrimary,
    surface = DarkwebObsidian,
    onSurface = DarkwebTextPrimary,
    surfaceVariant = Color(0xFF24060B),
    onSurfaceVariant = DarkwebTextMuted,
    outline = DarkwebBorder,
    outlineVariant = DarkwebBorderSubtle,
    surfaceContainerLowest = Color(0xFF020001),
    surfaceContainerLow = DarkwebSurfaceLow,
    surfaceContainer = DarkwebSurface,
    surfaceContainerHigh = DarkwebSurfaceHigh,
    surfaceContainerHighest = DarkwebSurfaceHighest
)

