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

// Expressive Violet Pulse palette
val AivoVioletLightColorScheme = lightColorScheme(
    primary = Color(0xFF6246EA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6DEFF),
    onPrimaryContainer = Color(0xFF20005D),
    secondary = Color(0xFF605B71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6DFF9),
    onSecondaryContainer = Color(0xFF1C192B),
    tertiary = Color(0xFF8C4678),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8EE),
    onTertiaryContainer = Color(0xFF39072E),
    background = Color(0xFFFCF8FF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFFCF8FF),
    onSurface = Color(0xFF1C1B20),
    surfaceVariant = Color(0xFFE6E0EC),
    onSurfaceVariant = Color(0xFF48454E),
    outline = Color(0xFF79757F),
    outlineVariant = Color(0xFFC9C4D0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F2FA),
    surfaceContainer = Color(0xFFF0ECF4),
    surfaceContainerHigh = Color(0xFFEAE6EF),
    surfaceContainerHighest = Color(0xFFE4E1E9)
)

val AivoVioletDarkColorScheme = darkColorScheme(
    primary = Color(0xFFCBBFFF),
    onPrimary = Color(0xFF340B9E),
    primaryContainer = Color(0xFF4B28C8),
    onPrimaryContainer = Color(0xFFE6DEFF),
    secondary = Color(0xFFCAC3DC),
    onSecondary = Color(0xFF312E41),
    secondaryContainer = Color(0xFF484458),
    onSecondaryContainer = Color(0xFFE6DFF9),
    tertiary = Color(0xFFFFAFE1),
    onTertiary = Color(0xFF551847),
    tertiaryContainer = Color(0xFF712F5F),
    onTertiaryContainer = Color(0xFFFFD8EE),
    background = Color(0xFF131218),
    onBackground = Color(0xFFE5E1E9),
    surface = Color(0xFF131218),
    onSurface = Color(0xFFE5E1E9),
    surfaceVariant = Color(0xFF48454E),
    onSurfaceVariant = Color(0xFFC9C4D0),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF48454E),
    surfaceContainerLowest = Color(0xFF0E0D13),
    surfaceContainerLow = Color(0xFF1C1B20),
    surfaceContainer = Color(0xFF201F25),
    surfaceContainerHigh = Color(0xFF2A292F),
    surfaceContainerHighest = Color(0xFF35343A)
)

// Expressive Coral Rose palette
val AivoCoralLightColorScheme = lightColorScheme(
    primary = Color(0xFFC73E59),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DE),
    onPrimaryContainer = Color(0xFF400014),
    secondary = Color(0xFF75565B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9DF),
    onSecondaryContainer = Color(0xFF2C1519),
    tertiary = Color(0xFF7A5732),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBC),
    onTertiaryContainer = Color(0xFF2C1600),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF22191A),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF22191A),
    surfaceVariant = Color(0xFFF3DDE0),
    onSurfaceVariant = Color(0xFF524345),
    outline = Color(0xFF847375),
    outlineVariant = Color(0xFFD6C2C4),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0F2),
    surfaceContainer = Color(0xFFFBEAE9),
    surfaceContainerHigh = Color(0xFFF5E4E4),
    surfaceContainerHighest = Color(0xFFEFDFDF)
)

val AivoCoralDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB1BF),
    onPrimary = Color(0xFF660023),
    primaryContainer = Color(0xFF9B203F),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = Color(0xFFE5BDC2),
    onSecondary = Color(0xFF43292D),
    secondaryContainer = Color(0xFF5C3F44),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFECBE91),
    onTertiary = Color(0xFF462A08),
    tertiaryContainer = Color(0xFF60401D),
    onTertiaryContainer = Color(0xFFFFDCBC),
    background = Color(0xFF1A1113),
    onBackground = Color(0xFFF0DEE0),
    surface = Color(0xFF1A1113),
    onSurface = Color(0xFFF0DEE0),
    surfaceVariant = Color(0xFF524345),
    onSurfaceVariant = Color(0xFFD6C2C4),
    outline = Color(0xFF9F8C8F),
    outlineVariant = Color(0xFF524345),
    surfaceContainerLowest = Color(0xFF140C0E),
    surfaceContainerLow = Color(0xFF22191B),
    surfaceContainer = Color(0xFF271D1F),
    surfaceContainerHigh = Color(0xFF322729),
    surfaceContainerHighest = Color(0xFF3D3234)
)

// Expressive Solar Amber palette
val AivoAmberLightColorScheme = lightColorScheme(
    primary = Color(0xFF9A5700),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCBE),
    onPrimaryContainer = Color(0xFF321900),
    secondary = Color(0xFF745943),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCBE),
    onSecondaryContainer = Color(0xFF2A1707),
    tertiary = Color(0xFF5B6237),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0E7B1),
    onTertiaryContainer = Color(0xFF191E00),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF211A14),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF211A14),
    surfaceVariant = Color(0xFFF3DFD1),
    onSurfaceVariant = Color(0xFF51443A),
    outline = Color(0xFF847469),
    outlineVariant = Color(0xFFD6C3B6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1E7),
    surfaceContainer = Color(0xFFFCEBE0),
    surfaceContainerHigh = Color(0xFFF6E5DA),
    surfaceContainerHighest = Color(0xFFF0DFD4)
)

val AivoAmberDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB870),
    onPrimary = Color(0xFF522C00),
    primaryContainer = Color(0xFF754100),
    onPrimaryContainer = Color(0xFFFFDCBE),
    secondary = Color(0xFFE3C0A5),
    onSecondary = Color(0xFF422C19),
    secondaryContainer = Color(0xFF5A422D),
    onSecondaryContainer = Color(0xFFFFDCBE),
    tertiary = Color(0xFFC4CB97),
    onTertiary = Color(0xFF2D330D),
    tertiaryContainer = Color(0xFF434A22),
    onTertiaryContainer = Color(0xFFE0E7B1),
    background = Color(0xFF18120D),
    onBackground = Color(0xFFEEE0D6),
    surface = Color(0xFF18120D),
    onSurface = Color(0xFFEEE0D6),
    surfaceVariant = Color(0xFF51443A),
    onSurfaceVariant = Color(0xFFD6C3B6),
    outline = Color(0xFF9F8E82),
    outlineVariant = Color(0xFF51443A),
    surfaceContainerLowest = Color(0xFF130D08),
    surfaceContainerLow = Color(0xFF211A14),
    surfaceContainer = Color(0xFF251E18),
    surfaceContainerHigh = Color(0xFF302822),
    surfaceContainerHighest = Color(0xFF3B332C)
)

// Expressive Emerald Forest palette
val AivoEmeraldLightColorScheme = lightColorScheme(
    primary = Color(0xFF146C43),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA2F4C1),
    onPrimaryContainer = Color(0xFF002111),
    secondary = Color(0xFF4E6354),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0E8D5),
    onSecondaryContainer = Color(0xFF0C1F14),
    tertiary = Color(0xFF3C6472),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC0E9FA),
    onTertiaryContainer = Color(0xFF001F28),
    background = Color(0xFFF5FBF5),
    onBackground = Color(0xFF171D19),
    surface = Color(0xFFF5FBF5),
    onSurface = Color(0xFF171D19),
    surfaceVariant = Color(0xFFDCE5DC),
    onSurfaceVariant = Color(0xFF414942),
    outline = Color(0xFF717972),
    outlineVariant = Color(0xFFC0C9C0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5EF),
    surfaceContainer = Color(0xFFE9EFE9),
    surfaceContainerHigh = Color(0xFFE4EAE4),
    surfaceContainerHighest = Color(0xFFDEE4DE)
)

val AivoEmeraldDarkColorScheme = darkColorScheme(
    primary = Color(0xFF86D8A6),
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF005230),
    onPrimaryContainer = Color(0xFFA2F4C1),
    secondary = Color(0xFFB5CCBA),
    onSecondary = Color(0xFF213528),
    secondaryContainer = Color(0xFF374B3D),
    onSecondaryContainer = Color(0xFFD0E8D5),
    tertiary = Color(0xFFA4CDDE),
    onTertiary = Color(0xFF063542),
    tertiaryContainer = Color(0xFF234C5A),
    onTertiaryContainer = Color(0xFFC0E9FA),
    background = Color(0xFF0F1511),
    onBackground = Color(0xFFDEE4DE),
    surface = Color(0xFF0F1511),
    onSurface = Color(0xFFDEE4DE),
    surfaceVariant = Color(0xFF414942),
    onSurfaceVariant = Color(0xFFC0C9C0),
    outline = Color(0xFF8A938B),
    outlineVariant = Color(0xFF414942),
    surfaceContainerLowest = Color(0xFF0A100C),
    surfaceContainerLow = Color(0xFF171D19),
    surfaceContainer = Color(0xFF1B211D),
    surfaceContainerHigh = Color(0xFF252B27),
    surfaceContainerHighest = Color(0xFF303632)
)

// Expressive Ocean Cobalt palette
val AivoCobaltLightColorScheme = lightColorScheme(
    primary = Color(0xFF1F58C9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF001945),
    secondary = Color(0xFF565E71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAE2F9),
    onSecondaryContainer = Color(0xFF131B2C),
    tertiary = Color(0xFF705575),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFAD8FD),
    onTertiaryContainer = Color(0xFF29132E),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF191B20),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF191B20),
    surfaceVariant = Color(0xFFE1E2EC),
    onSurfaceVariant = Color(0xFF44474F),
    outline = Color(0xFF757780),
    outlineVariant = Color(0xFFC4C6D0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FA),
    surfaceContainer = Color(0xFFEDEDFA),
    surfaceContainerHigh = Color(0xFFE7E8F0),
    surfaceContainerHighest = Color(0xFFE1E2EA)
)

val AivoCobaltDarkColorScheme = darkColorScheme(
    primary = Color(0xFFB0C6FF),
    onPrimary = Color(0xFF002D6F),
    primaryContainer = Color(0xFF00429C),
    onPrimaryContainer = Color(0xFFD9E2FF),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283041),
    secondaryContainer = Color(0xFF3E4759),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFFDDBCE0),
    onTertiary = Color(0xFF3F2844),
    tertiaryContainer = Color(0xFF573E5C),
    onTertiaryContainer = Color(0xFFFAD8FD),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE1E2EA),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE1E2EA),
    surfaceVariant = Color(0xFF44474F),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF44474F),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191B20),
    surfaceContainer = Color(0xFF1D2025),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A)
)

fun aivoColorSchemeFor(
    palette: com.mrx7014.aivo.core.preferences.AppColorPalette,
    dark: Boolean
): ColorScheme = when (palette) {
    com.mrx7014.aivo.core.preferences.AppColorPalette.TEAL -> if (dark) AivoDarkColorScheme else AivoLightColorScheme
    com.mrx7014.aivo.core.preferences.AppColorPalette.VIOLET -> if (dark) AivoVioletDarkColorScheme else AivoVioletLightColorScheme
    com.mrx7014.aivo.core.preferences.AppColorPalette.CORAL -> if (dark) AivoCoralDarkColorScheme else AivoCoralLightColorScheme
    com.mrx7014.aivo.core.preferences.AppColorPalette.AMBER -> if (dark) AivoAmberDarkColorScheme else AivoAmberLightColorScheme
    com.mrx7014.aivo.core.preferences.AppColorPalette.EMERALD -> if (dark) AivoEmeraldDarkColorScheme else AivoEmeraldLightColorScheme
    com.mrx7014.aivo.core.preferences.AppColorPalette.COBALT -> if (dark) AivoCobaltDarkColorScheme else AivoCobaltLightColorScheme
}

fun paletteSwatchColors(
    palette: com.mrx7014.aivo.core.preferences.AppColorPalette
): Pair<Color, Color> = when (palette) {
    com.mrx7014.aivo.core.preferences.AppColorPalette.TEAL -> Color(0xFF006A64) to Color(0xFF80D5CD)
    com.mrx7014.aivo.core.preferences.AppColorPalette.VIOLET -> Color(0xFF6246EA) to Color(0xFFCBBFFF)
    com.mrx7014.aivo.core.preferences.AppColorPalette.CORAL -> Color(0xFFC73E59) to Color(0xFFFFB1BF)
    com.mrx7014.aivo.core.preferences.AppColorPalette.AMBER -> Color(0xFF9A5700) to Color(0xFFFFB870)
    com.mrx7014.aivo.core.preferences.AppColorPalette.EMERALD -> Color(0xFF146C43) to Color(0xFF86D8A6)
    com.mrx7014.aivo.core.preferences.AppColorPalette.COBALT -> Color(0xFF1F58C9) to Color(0xFFB0C6FF)
}

