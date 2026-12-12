package io.github.swopnil.birthmark.feature.today

import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.ui.components.InitialsAvatar
import io.github.swopnil.birthmark.ui.components.SectionHeader
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor
import io.github.swopnil.birthmark.ui.format.rememberDateFormatters
import java.time.format.DateTimeFormatter
import org.koin.compose.viewmodel.koinViewModel

internal val UpcomingTopShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 4.dp,
    bottomEnd = 4.dp,
)
internal val UpcomingBottomShape = RoundedCornerShape(
    topStart = 4.dp,
    topEnd = 4.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)
internal val UpcomingMiddleShape = RoundedCornerShape(4.dp)
internal val UpcomingSingleShape = RoundedCornerShape(20.dp)

@Composable
fun TodayScreen(
    onAddEvent: () -> Unit,
    onSeeAll: () -> Unit,
    onPersonClick: (Long) -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatters = rememberDateFormatters()
    val context = LocalContext.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 12.dp,
            bottom = 160.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = state.today.format(dateFormatters.weekday).uppercase(locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        item {
            if (state.todayPeople.isEmpty()) {
                EmptyTodayCard(
                    next = state.upcoming.firstOrNull(),
                    onAddEvent = onAddEvent,
                    onViewNext = { entry -> onPersonClick(entry.person.id) },
                )
            } else {
                TodayHero(
                    people = state.todayPeople,
                    onViewProfile = { onPersonClick(state.todayPeople.first().person.id) },
                    onSendWishes = { entry ->
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, entry.shareText())
                        }
                        context.startActivity(Intent.createChooser(share, "Send wishes"))
                    },
                )
            }
        }

        if (state.totalPeople > 0) {
            item {
                MonthSummary(
                    totalPeople = state.totalPeople,
                    thisMonth = state.thisMonth,
                    birthdaysOnly = !state.eventScope.includesOtherEvents,
                )
            }
        }

        if (state.favorites.isNotEmpty()) {
            item {
                SectionHeader(title = "Favorites")
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.favorites.forEachIndexed { index, entry ->
                        UpcomingRow(
                            entry = entry,
                            dateFormatter = dateFormatters.short,
                            shape = when {
                                state.favorites.size == 1 -> UpcomingSingleShape
                                index == 0 -> UpcomingTopShape
                                index == state.favorites.lastIndex -> UpcomingBottomShape
                                else -> UpcomingMiddleShape
                            },
                            onClick = { onPersonClick(entry.person.id) },
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Coming up",
                actionLabel = "See all",
                onAction = onSeeAll,
            )
        }

        item {
            if (state.upcoming.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = LocalBirthMarkCardColor.current,
                ) {
                    Text(
                        text = if (state.eventScope.includesOtherEvents) {
                            "No more events coming up. Add someone to start the countdown."
                        } else {
                            "No more birthdays coming up. Add someone to start the countdown."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                val visible = state.upcoming.take(3)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    visible.forEachIndexed { index, entry ->
                        UpcomingRow(
                            entry = entry,
                            dateFormatter = dateFormatters.short,
                            shape = when {
                                visible.size == 1 -> UpcomingSingleShape
                                index == 0 -> UpcomingTopShape
                                index == visible.lastIndex -> UpcomingBottomShape
                                else -> UpcomingMiddleShape
                            },
                            onClick = { onPersonClick(entry.person.id) },
                        )
                    }
                }
            }
        }
    }
}
