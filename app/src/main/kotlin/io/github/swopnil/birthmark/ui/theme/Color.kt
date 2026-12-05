package io.github.swopnil.birthmark.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val BrandOrange = Color(0xFF8F4E00)
private val BrandOrangeLight = Color(0xFFFFB86F)
private val BrandPeach = Color(0xFFFFDCC2)
private val BrandOlive = Color(0xFF5B6237)
private val BrandCream = Color(0xFFFFF8F4)
private val BrandInk = Color(0xFF211A13)

internal val LightColors = lightColorScheme(
    primary = BrandOrange,
    onPrimary = Color.White,
    primaryContainer = BrandPeach,
    onPrimaryContainer = Color(0xFF2E1500),
    inversePrimary = BrandOrangeLight,
    secondary = Color(0xFF745943),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4DDC8),
    onSecondaryContainer = Color(0xFF2A1808),
    tertiary = BrandOlive,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E8B6),
    onTertiaryContainer = Color(0xFF181E00),
    background = BrandCream,
    onBackground = BrandInk,
    surface = BrandCream,
    onSurface = BrandInk,
    surfaceVariant = Color(0xFFF2DFD0),
    onSurfaceVariant = Color(0xFF51443A),
    surfaceTint = BrandOrange,
    inverseSurface = Color(0xFF37302A),
    inverseOnSurface = Color(0xFFFCEEE4),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF83746A),
    outlineVariant = Color(0xFFD6C3B7),
    scrim = Color.Black,
    surfaceBright = Color(0xFFFFF8F4),
    surfaceDim = Color(0xFFE7D8CD),
    surfaceContainer = Color(0xFFFBEBE1),
    surfaceContainerHigh = Color(0xFFF5E6DB),
    surfaceContainerHighest = Color(0xFFEFE0D6),
    surfaceContainerLow = Color(0xFFFFF1E8),
    surfaceContainerLowest = Color.White,
)

internal val DarkColors = darkColorScheme(
    primary = BrandOrangeLight,
    onPrimary = Color(0xFF4C2700),
    primaryContainer = Color(0xFF6E3B00),
    onPrimaryContainer = BrandPeach,
    inversePrimary = BrandOrange,
    secondary = Color(0xFFE2C1A6),
    onSecondary = Color(0xFF412D1B),
    secondaryContainer = Color(0xFF59432F),
    onSecondaryContainer = BrandPeach,
    tertiary = Color(0xFFC4CC9C),
    onTertiary = Color(0xFF2D340C),
    tertiaryContainer = Color(0xFF434A21),
    onTertiaryContainer = Color(0xFFE0E8B6),
    background = Color(0xFF19120C),
    onBackground = Color(0xFFEFE0D6),
    surface = Color(0xFF19120C),
    onSurface = Color(0xFFEFE0D6),
    surfaceVariant = Color(0xFF51443A),
    onSurfaceVariant = Color(0xFFD6C3B7),
    surfaceTint = BrandOrangeLight,
    inverseSurface = Color(0xFFEFE0D6),
    inverseOnSurface = Color(0xFF37302A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF9F8D81),
    outlineVariant = Color(0xFF51443A),
    scrim = Color.Black,
    surfaceBright = Color(0xFF41372F),
    surfaceDim = Color(0xFF19120C),
    surfaceContainer = Color(0xFF251E17),
    surfaceContainerHigh = Color(0xFF302820),
    surfaceContainerHighest = Color(0xFF3B332B),
    surfaceContainerLow = Color(0xFF211A13),
    surfaceContainerLowest = Color(0xFF140D07),
)
