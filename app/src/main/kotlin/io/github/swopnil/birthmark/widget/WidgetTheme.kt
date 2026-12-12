package io.github.swopnil.birthmark.widget

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders as material3ColorProviders
import io.github.swopnil.birthmark.core.data.UserSettings
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.ui.theme.colorSchemeFor
import io.github.swopnil.birthmark.ui.theme.colorSchemePreset

/**
 * Resolves the app's Material 3 colour scheme for a widget composition.
 *
 * Glance cannot host [androidx.compose.material3.MaterialExpressiveTheme], so the
 * expressive look is carried by the same colour roles, large rounded surfaces
 * and the widget-specific typography used in [NextUpContent].
 */
internal fun widgetColorProviders(
    context: Context,
    settings: UserSettings,
): ColorProviders {
    val lightScheme = schemeFor(context, settings, dark = false)
    val darkScheme = schemeFor(context, settings, dark = true)
    return when (settings.appearanceMode) {
        AppearanceMode.System ->
            material3ColorProviders(lightScheme.forWidget(), darkScheme.forWidget())

        AppearanceMode.Light -> material3ColorProviders(lightScheme.forWidget())
        AppearanceMode.Dark -> material3ColorProviders(darkScheme.forWidget())
    }
}

private fun schemeFor(
    context: Context,
    settings: UserSettings,
    dark: Boolean,
): ColorScheme {
    val dynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        else -> colorSchemeFor(colorSchemePreset(settings.colorSchemeId), dark)
    }
}

private fun ColorScheme.forWidget(): ColorScheme = copy(
    background = surfaceContainerHigh,
    surface = surfaceContainerHigh,
)
