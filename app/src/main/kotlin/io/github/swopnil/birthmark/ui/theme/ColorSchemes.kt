package io.github.swopnil.birthmark.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeTonalSpot
import io.github.swopnil.birthmark.core.model.DEFAULT_COLOR_SCHEME_ID
import java.util.concurrent.ConcurrentHashMap

data class ColorSchemePreset(
    val id: String,
    val label: String,
    val seed: Color?,
)

private val schemeCache = ConcurrentHashMap<Pair<String, Boolean>, ColorScheme>()
private val previewCache = ConcurrentHashMap<Pair<String, Boolean>, List<Color>>()

internal val ColorSchemePresets = listOf(
    ColorSchemePreset(
        id = DEFAULT_COLOR_SCHEME_ID,
        label = "BirthMark",
        seed = null,
    ),
    ColorSchemePreset(
        id = "amethyst",
        label = "Amethyst",
        seed = Color(0xFF6750A4),
    ),
    ColorSchemePreset(
        id = "ocean",
        label = "Ocean",
        seed = Color(0xFF006A6A),
    ),
    ColorSchemePreset(
        id = "forest",
        label = "Forest",
        seed = Color(0xFF3F6653),
    ),
    ColorSchemePreset(
        id = "rose",
        label = "Rose",
        seed = Color(0xFF9C4146),
    ),
    ColorSchemePreset(
        id = "indigo",
        label = "Indigo",
        seed = Color(0xFF4355B9),
    ),
    ColorSchemePreset(
        id = "slate",
        label = "Slate",
        seed = Color(0xFF4A5C6A),
    ),
    ColorSchemePreset(
        id = "sand",
        label = "Sand",
        seed = Color(0xFF7A5900),
    ),
)

internal fun colorSchemePreset(id: String): ColorSchemePreset =
    ColorSchemePresets.firstOrNull { it.id == id } ?: ColorSchemePresets.first()

internal fun ColorSchemePreset.previewColors(dark: Boolean): List<Color> =
    previewCache.getOrPut(id to dark) {
        val seed = seed
        if (seed == null) {
            val colors = if (dark) DarkColors else LightColors
            listOf(colors.primary, colors.secondary, colors.tertiary)
        } else {
            val scheme = schemeFor(seed, dark)
            val colors = MaterialDynamicColors()
            listOf(
                Color(colors.primary.getArgb(scheme)),
                Color(colors.secondary.getArgb(scheme)),
                Color(colors.tertiary.getArgb(scheme)),
            )
        }
    }

internal fun colorSchemeFor(
    preset: ColorSchemePreset,
    dark: Boolean,
): ColorScheme =
    schemeCache.getOrPut(preset.id to dark) {
        val seed = preset.seed ?: return@getOrPut if (dark) DarkColors else LightColors
        val scheme = schemeFor(seed, dark)
        val colors = MaterialDynamicColors()
        fun role(block: MaterialDynamicColors.() -> DynamicColor): Color =
            Color(colors.block().getArgb(scheme))

        val base = if (dark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = role { primary },
            onPrimary = role { onPrimary },
            primaryContainer = role { primaryContainer },
            onPrimaryContainer = role { onPrimaryContainer },
            inversePrimary = role { inversePrimary },
            secondary = role { secondary },
            onSecondary = role { onSecondary },
            secondaryContainer = role { secondaryContainer },
            onSecondaryContainer = role { onSecondaryContainer },
            tertiary = role { tertiary },
            onTertiary = role { onTertiary },
            tertiaryContainer = role { tertiaryContainer },
            onTertiaryContainer = role { onTertiaryContainer },
            background = role { background },
            onBackground = role { onBackground },
            surface = role { surface },
            onSurface = role { onSurface },
            surfaceVariant = role { surfaceVariant },
            onSurfaceVariant = role { onSurfaceVariant },
            surfaceTint = role { surfaceTint },
            inverseSurface = role { inverseSurface },
            inverseOnSurface = role { inverseOnSurface },
            error = role { error },
            onError = role { onError },
            errorContainer = role { errorContainer },
            onErrorContainer = role { onErrorContainer },
            outline = role { outline },
            outlineVariant = role { outlineVariant },
            scrim = role { scrim },
            surfaceBright = role { surfaceBright },
            surfaceDim = role { surfaceDim },
            surfaceContainer = role { surfaceContainer },
            surfaceContainerHigh = role { surfaceContainerHigh },
            surfaceContainerHighest = role { surfaceContainerHighest },
            surfaceContainerLow = role { surfaceContainerLow },
            surfaceContainerLowest = role { surfaceContainerLowest },
        )
    }

private fun schemeFor(seed: Color, dark: Boolean): DynamicScheme =
    SchemeTonalSpot(
        Hct.fromInt(seed.toArgb()),
        dark,
        0.0,
        ColorSpec.SpecVersion.SPEC_2025,
        DynamicScheme.Platform.PHONE,
    )
