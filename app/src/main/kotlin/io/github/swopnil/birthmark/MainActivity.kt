package io.github.swopnil.birthmark

import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.app.NotificationManagerCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.DEFAULT_COLOR_SCHEME_ID
import io.github.swopnil.birthmark.core.model.DateFormatStyle
import io.github.swopnil.birthmark.core.reminder.ReminderActionReceiver
import io.github.swopnil.birthmark.core.reminder.ReminderDeliveryStore
import io.github.swopnil.birthmark.feature.onboarding.OnboardingScreen
import io.github.swopnil.birthmark.feature.onboarding.StartupViewModel
import io.github.swopnil.birthmark.ui.BirthMarkRoot
import io.github.swopnil.birthmark.ui.theme.BirthMarkTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val startupViewModel: StartupViewModel by viewModel()
    private val contentReady = MutableStateFlow(false)
    private val openPersonId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNotificationOpen(intent)

        splashScreen.setKeepOnScreenCondition {
            startupViewModel.settings.value == null || !contentReady.value
        }
        splashScreen.setOnExitAnimationListener { provider ->
            provider.view.animate()
                .alpha(0f)
                .setDuration(120L)
                .withEndAction { provider.remove() }
                .start()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                startupViewModel.settings
                    .filterNotNull()
                    .map { it.highRefreshRate }
                    .distinctUntilChanged()
                    .collect(::applyRefreshRate)
            }
        }

        setContent {
            val settings by startupViewModel.settings.collectAsStateWithLifecycle()
            val pendingPersonId by openPersonId.collectAsStateWithLifecycle()
            val current = settings

            LaunchedEffect(current) {
                if (current != null) {
                    withFrameNanos { }
                    contentReady.value = true
                }
            }

            BirthMarkTheme(
                appearanceMode = current?.appearanceMode ?: AppearanceMode.System,
                dynamicColor = current?.dynamicColor ?: true,
                colorSchemeId = current?.colorSchemeId ?: DEFAULT_COLOR_SCHEME_ID,
                expressiveMotion = current?.expressiveMotion ?: true,
                useSystemFont = current?.useSystemFont ?: false,
                dateFormatStyle = current?.dateFormatStyle ?: DateFormatStyle.DayMonthYear,
            ) {
                when {
                    current == null -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    )

                    !current.onboardingCompleted -> OnboardingScreen(
                        settings = current,
                        onDone = startupViewModel::completeOnboarding,
                        viewModel = startupViewModel,
                    )

                    else -> BirthMarkRoot(
                        openPersonId = pendingPersonId,
                        onOpenPersonHandled = { openPersonId.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationOpen(intent)
    }

    private fun handleNotificationOpen(intent: Intent) {
        val notificationId = intent.getIntExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, -1)
        if (notificationId >= 0) {
            ReminderDeliveryStore(this).markIgnoreDismiss(notificationId)
            NotificationManagerCompat.from(this).cancel(notificationId)
        }
        intent.openPersonIdOrNull()?.let { openPersonId.value = it }
    }

    private fun Intent.openPersonIdOrNull(): Long? =
        getLongExtra(EXTRA_OPEN_PERSON_ID, -1L).takeIf { it > 0L }

    private fun applyRefreshRate(enabled: Boolean) {
        val attributes = window.attributes
        if (!enabled) {
            attributes.preferredRefreshRate = 0f
            attributes.preferredDisplayModeId = 0
            window.attributes = attributes
            return
        }

        val display = getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)
        val currentMode = display?.mode
        val fastestMode = display?.supportedModes
            ?.filter { mode ->
                currentMode == null ||
                    (mode.physicalWidth == currentMode.physicalWidth &&
                        mode.physicalHeight == currentMode.physicalHeight)
            }
            ?.maxByOrNull { it.refreshRate }

        if (fastestMode != null) {
            attributes.preferredRefreshRate = fastestMode.refreshRate
            attributes.preferredDisplayModeId = fastestMode.modeId
        } else {
            attributes.preferredRefreshRate = 120f
        }
        window.attributes = attributes
    }

    companion object {
        const val EXTRA_OPEN_PERSON_ID = "io.github.swopnil.birthmark.extra.OPEN_PERSON_ID"
    }
}
