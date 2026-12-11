package io.github.swopnil.birthmark.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.DEFAULT_COLOR_SCHEME_ID
import io.github.swopnil.birthmark.core.model.DateFormatStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val LocalBirthMarkCardColor = staticCompositionLocalOf { Color.Transparent }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalDateFormatStyle = staticCompositionLocalOf { DateFormatStyle.DayMonthYear }

private val BirthMarkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BirthMarkTheme(
    appearanceMode: AppearanceMode = AppearanceMode.System,
    dynamicColor: Boolean = true,
    colorSchemeId: String = DEFAULT_COLOR_SCHEME_ID,
    expressiveMotion: Boolean = true,
    useSystemFont: Boolean = false,
    dateFormatStyle: DateFormatStyle = DateFormatStyle.DayMonthYear,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = when (appearanceMode) {
        AppearanceMode.System -> isSystemInDarkTheme()
        AppearanceMode.Light -> false
        AppearanceMode.Dark -> true
    }
    val fallbackScheme = remember(colorSchemeId, darkTheme) {
        colorSchemeFor(colorSchemePreset(colorSchemeId), darkTheme)
    }
    val colorScheme = remember(context, darkTheme, dynamicColor, fallbackScheme) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
                dynamicDarkColorScheme(context)

            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                dynamicLightColorScheme(context)

            else -> fallbackScheme
        }
    }
    val typography = remember(useSystemFont) { birthMarkTypography(useSystemFont) }
    val motionScheme = remember(expressiveMotion) {
        if (expressiveMotion) MotionScheme.expressive() else MotionScheme.standard()
    }
    val isDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val cardColor = remember(colorScheme, isDynamic) {
        if (isDynamic) {
            colorScheme.onSurface
                .copy(alpha = 0.08f)
                .compositeOver(colorScheme.surfaceContainerHigh)
        } else {
            colorScheme.surfaceContainerHigh
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = motionScheme,
        shapes = BirthMarkShapes,
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colorScheme.onBackground,
            LocalBirthMarkCardColor provides cardColor,
            LocalIsDarkTheme provides darkTheme,
            LocalDateFormatStyle provides dateFormatStyle,
            content = content,
        )
    }
}
