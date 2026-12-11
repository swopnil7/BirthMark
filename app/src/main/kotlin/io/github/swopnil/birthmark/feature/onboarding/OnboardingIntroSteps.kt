package io.github.swopnil.birthmark.feature.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.UserSettings
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.DateFormatStyle
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.ui.components.ConnectedChoiceRow
import io.github.swopnil.birthmark.ui.components.DateFormatChoice
import io.github.swopnil.birthmark.ui.components.ReminderTimeDialog
import io.github.swopnil.birthmark.ui.components.SectionLabel
import io.github.swopnil.birthmark.ui.components.SettingRow
import io.github.swopnil.birthmark.ui.components.SettingTone
import io.github.swopnil.birthmark.ui.components.SettingsBottomShape
import io.github.swopnil.birthmark.ui.components.SettingsCard
import io.github.swopnil.birthmark.ui.components.SettingsMiddleShape
import io.github.swopnil.birthmark.ui.components.SettingsSingleShape
import io.github.swopnil.birthmark.ui.components.SettingsTopShape
import io.github.swopnil.birthmark.ui.format.reminderTimeLabel
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor
import java.time.LocalTime
import kotlinx.coroutines.launch

@Composable
internal fun WelcomeStep(
    settings: UserSettings,
    onSetEventScope: (EventScope) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(36.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Cake,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Birthdays,\nkept close.",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "A calm, private home for the dates you never want to forget.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FeatureRow(
                icon = Icons.Rounded.CalendarMonth,
                title = "Seven calendars, one place",
                subtitle = "Add dates in the calendar you know",
                shape = SettingsTopShape,
                tone = SettingTone.Primary,
            )
            FeatureRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "A gentle nudge",
                subtitle = "One quiet reminder on the day",
                shape = SettingsMiddleShape,
                tone = SettingTone.Secondary,
            )
            FeatureRow(
                icon = Icons.Rounded.Lock,
                title = "Private by default",
                subtitle = "Everything stays on your device",
                shape = SettingsBottomShape,
                tone = SettingTone.Tertiary,
            )
        }

        SectionLabel("What to track")
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.Cake,
                title = "Birthdays only",
                shape = SettingsSingleShape,
                subtitle = "You can add anniversaries and other dates later",
                tone = SettingTone.Primary,
                trailing = {
                    Switch(
                        checked = settings.eventScope == EventScope.BIRTHDAYS_ONLY,
                        onCheckedChange = { birthdaysOnly ->
                            onSetEventScope(
                                if (birthdaysOnly) {
                                    EventScope.BIRTHDAYS_ONLY
                                } else {
                                    EventScope.ALL_EVENTS
                                },
                            )
                        },
                    )
                },
            )
        }
    }
}

@Composable
internal fun AppearanceStep(
    settings: UserSettings,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAppearanceMode: (AppearanceMode) -> Unit,
    onSetUseSystemFont: (Boolean) -> Unit,
    onSetHighRefreshRate: (Boolean) -> Unit,
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    StepColumn(
        title = "Make it yours",
        subtitle = "Choose how BirthMark looks and moves.",
    ) {
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.Palette,
                title = "Dynamic colour",
                shape = SettingsTopShape,
                subtitle = if (dynamicSupported) {
                    "Follow your wallpaper"
                } else {
                    "Requires Android 12 or newer"
                },
                tone = SettingTone.Primary,
                trailing = {
                    Switch(
                        checked = settings.dynamicColor && dynamicSupported,
                        onCheckedChange = onSetDynamicColor,
                        enabled = dynamicSupported,
                    )
                },
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = SettingsMiddleShape,
                color = LocalBirthMarkCardColor.current,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    ConnectedChoiceRow(
                        options = AppearanceMode.entries,
                        selected = settings.appearanceMode,
                        onSelected = onSetAppearanceMode,
                        label = { it.label },
                    )
                }
            }
            SettingRow(
                icon = Icons.Rounded.TextFields,
                title = "System font",
                shape = SettingsMiddleShape,
                subtitle = "Use your device font instead of Google Sans",
                tone = SettingTone.Secondary,
                trailing = {
                    Switch(
                        checked = settings.useSystemFont,
                        onCheckedChange = onSetUseSystemFont,
                    )
                },
            )
            SettingRow(
                icon = Icons.Rounded.Speed,
                title = "High refresh rate",
                shape = SettingsBottomShape,
                subtitle = "Keep the display at 120 Hz",
                tone = SettingTone.Tertiary,
                trailing = {
                    Switch(
                        checked = settings.highRefreshRate,
                        onCheckedChange = onSetHighRefreshRate,
                    )
                },
            )
        }
    }
}
