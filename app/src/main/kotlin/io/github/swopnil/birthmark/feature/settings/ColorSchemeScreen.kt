package io.github.swopnil.birthmark.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.ui.components.ColorSchemeGrid
import io.github.swopnil.birthmark.ui.components.SettingRow
import io.github.swopnil.birthmark.ui.components.SettingTone
import io.github.swopnil.birthmark.ui.components.SectionLabel
import io.github.swopnil.birthmark.ui.components.SettingsCard
import io.github.swopnil.birthmark.ui.components.SettingsSingleShape
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorSchemeScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Colour scheme",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(start = 20.dp, end = 20.dp, bottom = 40.dp),
        ) {
            Text(
                text = "Make BirthMark feel like yours.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionLabel("Appearance")
            SettingsCard {
                SettingRow(
                    icon = Icons.Rounded.Palette,
                    title = "Dynamic colour",
                    shape = SettingsSingleShape,
                    subtitle = if (dynamicSupported) {
                        "Pull colours from your wallpaper"
                    } else {
                        "Requires Android 12 or newer"
                    },
                    tone = SettingTone.Primary,
                    trailing = {
                        Switch(
                            checked = settings.dynamicColor && dynamicSupported,
                            onCheckedChange = viewModel::setDynamicColor,
                            enabled = dynamicSupported,
                        )
                    },
                )
            }

            SectionLabel("Palettes")
            Text(
                text = if (settings.dynamicColor) {
                    "Turn off dynamic colour to pick a palette."
                } else {
                    "Choose the palette used across the app."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
            ColorSchemeGrid(
                selectedId = if (settings.dynamicColor) "" else settings.colorSchemeId,
                onSelect = { preset -> viewModel.setColorScheme(preset.id) },
                enabled = !settings.dynamicColor,
            )
        }
    }
}
