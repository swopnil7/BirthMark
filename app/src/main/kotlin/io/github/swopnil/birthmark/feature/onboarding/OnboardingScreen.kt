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

private const val STEP_COUNT = 4

@Composable
fun OnboardingScreen(
    settings: UserSettings,
    onDone: () -> Unit,
    viewModel: StartupViewModel,
) {
    val pagerState = rememberPagerState(pageCount = { STEP_COUNT })
    val page = pagerState.currentPage
    val scope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.motionScheme
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun goToStep(step: Int) {
        scope.launch {
            pagerState.animateScrollToPage(
                page = step.coerceIn(0, STEP_COUNT - 1),
                animationSpec = motionScheme.defaultSpatialSpec(),
            )
        }
    }

    BackHandler(enabled = page > 0) {
        goToStep(page - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Cake,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "BirthMark",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDone,
            ) {
                Text("Skip")
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(STEP_COUNT) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(
                                color = if (index <= page) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
            Text(
                text = "Step ${page + 1} of $STEP_COUNT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            userScrollEnabled = false,
        ) { step ->
            when (step) {
                0 -> WelcomeStep(
                    settings = settings,
                    onSetEventScope = viewModel::setEventScope,
                )
                1 -> AppearanceStep(
                    settings = settings,
                    onSetDynamicColor = viewModel::setDynamicColor,
                    onSetAppearanceMode = viewModel::setAppearanceMode,
                    onSetUseSystemFont = viewModel::setUseSystemFont,
                    onSetHighRefreshRate = viewModel::setHighRefreshRate,
                )

                2 -> DateStep(
                    settings = settings,
                    onSetActiveCalendars = viewModel::setActiveCalendars,
                    onSetDefaultCalendar = viewModel::setDefaultCalendar,
                    onSetDateFormat = viewModel::setDateFormatStyle,
                )

                else -> ReminderStep(
                    settings = settings,
                    onSetDefaultReminderTime = viewModel::setDefaultReminderTime,
                    onSetQuietHours = viewModel::setQuietHoursEnabled,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (page > 0) {
                TextButton(onClick = { goToStep(page - 1) }) {
                    Text("Back")
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (page == STEP_COUNT - 1) {
                        requestNotificationPermission()
                        onDone()
                    } else {
                        goToStep(page + 1)
                    }
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .widthIn(min = 168.dp)
                    .height(52.dp),
            ) {
                Text(
                    text = if (page == STEP_COUNT - 1) "Get started" else "Continue",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
