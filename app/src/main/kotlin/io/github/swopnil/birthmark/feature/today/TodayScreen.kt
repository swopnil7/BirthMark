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

private val UpcomingTopShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 4.dp,
    bottomEnd = 4.dp,
)
private val UpcomingBottomShape = RoundedCornerShape(
    topStart = 4.dp,
    topEnd = 4.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)
private val UpcomingMiddleShape = RoundedCornerShape(4.dp)
private val UpcomingSingleShape = RoundedCornerShape(20.dp)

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

@Composable
private fun TodayHero(
    people: List<PersonEventOccurrence>,
    onViewProfile: () -> Unit,
    onSendWishes: (PersonEventOccurrence) -> Unit,
) {
    val entry = people.first()
    val person = entry.person
    val colorScheme = MaterialTheme.colorScheme
    val gradient = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer,
            colorScheme.tertiaryContainer,
            colorScheme.secondaryContainer,
        ),
    )
    val confettiColors = listOf(
        colorScheme.primary.copy(alpha = 0.20f),
        colorScheme.tertiary.copy(alpha = 0.24f),
        colorScheme.secondary.copy(alpha = 0.20f),
    )
    val motionScheme = MaterialTheme.motionScheme
    val viewProfileInteraction = remember { MutableInteractionSource() }
    val viewProfilePressed by viewProfileInteraction.collectIsPressedAsState()
    val viewProfileChevronOffset by animateDpAsState(
        targetValue = if (viewProfilePressed) 3.dp else 0.dp,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "viewProfileChevronOffset",
    )
    val viewProfileChevronScale by animateFloatAsState(
        targetValue = if (viewProfilePressed) 0.88f else 1f,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "viewProfileChevronScale",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(gradient)
            .padding(18.dp),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val spots = listOf(
                0.92f to 0.12f,
                0.80f to 0.70f,
                0.62f to 0.20f,
                0.98f to 0.46f,
                0.52f to 0.82f,
            )
            spots.forEachIndexed { index, (x, y) ->
                drawCircle(
                    color = confettiColors[index % confettiColors.size],
                    radius = (6 + (index % 3) * 5).dp.toPx(),
                    center = Offset(size.width * x, size.height * y),
                )
            }
        }

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (entry.isBirthday) {
                        Icons.Rounded.Cake
                    } else {
                        Icons.Rounded.Celebration
                    },
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (entry.isBirthday) {
                        "TODAY'S BIRTHDAY"
                    } else {
                        "TODAY'S ${entry.eventLabel.uppercase()}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onPrimaryContainer,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (people.size > 1) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "+${people.size - 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(
                    name = person.name,
                    size = 56.dp,
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    contactId = person.contactId,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = entry.todayStatus(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onSendWishes(entry) },
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        bottomStart = 18.dp,
                        topEnd = 6.dp,
                        bottomEnd = 6.dp,
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = if (entry.isMemorial) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.Celebration
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (entry.isMemorial) "Remember" else "Send wishes")
                }
                Surface(
                    onClick = onViewProfile,
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(
                        topStart = 6.dp,
                        bottomStart = 6.dp,
                        topEnd = 18.dp,
                        bottomEnd = 18.dp,
                    ),
                    color = colorScheme.surface,
                    contentColor = colorScheme.onSurface,
                    interactionSource = viewProfileInteraction,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "View profile",
                            modifier = Modifier
                                .offset(x = viewProfileChevronOffset)
                                .graphicsLayer {
                                    scaleX = viewProfileChevronScale
                                    scaleY = viewProfileChevronScale
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTodayCard(
    next: PersonEventOccurrence?,
    onAddEvent: () -> Unit,
    onViewNext: (PersonEventOccurrence) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val nextInteraction = remember { MutableInteractionSource() }
    val nextPressed by nextInteraction.collectIsPressedAsState()
    val nextChevronOffset by animateDpAsState(
        targetValue = if (nextPressed) 3.dp else 0.dp,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "nextChevronOffset",
    )

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = LocalBirthMarkCardColor.current,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Cake,
                            contentDescription = null,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "A quiet day",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "No events today. Enjoy the calm.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (next != null) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    onClick = { onViewNext(next) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    interactionSource = nextInteraction,
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InitialsAvatar(
                            name = next.person.name,
                            size = 40.dp,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            contactId = next.person.contactId,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "NEXT UP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = next.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append(next.eventLabel)
                                    append(" · ")
                                    append(
                                        if (next.next.daysUntil == 1L) {
                                            "Tomorrow"
                                        } else {
                                            "In ${next.next.daysUntil} days"
                                        },
                                    )
                                    next.ageLabel()?.let {
                                        append(" · ")
                                        append(it)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.offset(x = nextChevronOffset),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilledTonalButton(
                    onClick = onAddEvent,
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        bottomStart = 18.dp,
                        topEnd = if (next == null) 18.dp else 6.dp,
                        bottomEnd = if (next == null) 18.dp else 6.dp,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Add someone")
                }
                if (next != null) {
                    Button(
                        onClick = { onViewNext(next) },
                        shape = RoundedCornerShape(
                            topStart = 6.dp,
                            bottomStart = 6.dp,
                            topEnd = 18.dp,
                            bottomEnd = 18.dp,
                        ),
                    ) {
                        Text("View")
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingRow(
    entry: PersonEventOccurrence,
    dateFormatter: DateTimeFormatter,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
) {
    val person = entry.person
    val next = entry.next
    val calendar = CalendarSystems.byId(entry.calendarId) ?: CalendarSystems.default
    val dateLabel = if (calendar.id == CalendarSystems.gregorian.id) {
        next.date.format(dateFormatter)
    } else {
        "${next.calendarDate.day} ${calendar.monthLabel(next.calendarDate)}"
    }
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val chevronOffset by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "upcomingChevronOffset",
    )

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = LocalBirthMarkCardColor.current,
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(
                name = person.name,
                size = 38.dp,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                contactId = person.contactId,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(entry.eventLabel)
                        append(" · ")
                        append(dateLabel)
                        entry.ageLabel()?.let {
                            append(" · ")
                            append(it)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Text(
                    text = if (next.daysUntil == 0L) "Today" else "${next.daysUntil}d",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .offset(x = chevronOffset),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MonthSummary(
    totalPeople: Int,
    thisMonth: Int,
    birthdaysOnly: Boolean,
) {
    val summary = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
            append(totalPeople.toString())
        }
        append(if (totalPeople == 1) " person · " else " people · ")
        if (thisMonth == 0) {
            append(if (birthdaysOnly) "no birthdays left this month" else "no events left this month")
        } else {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(thisMonth.toString())
            }
            if (birthdaysOnly) {
                append(if (thisMonth == 1) " birthday left this month" else " birthdays left this month")
            } else {
                append(if (thisMonth == 1) " event left this month" else " events left this month")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LocalBirthMarkCardColor.current,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}


private fun PersonEventOccurrence.todayStatus(): String = when {
    isBirthday -> next.age?.let { "Turns $it today" } ?: "Birthday today"
    isMemorial -> "Remembering today"
    event?.type == EventType.ANNIVERSARY ->
        next.age?.let { "$it years today" } ?: "Anniversary today"
    event?.type == EventType.NAMEDAY -> "Name day today"
    else -> "Event today"
}

private fun PersonEventOccurrence.shareText(): String = when {
    isBirthday -> "Happy birthday, ${person.name}!"
    isMemorial -> "Thinking of you today, ${person.name}."
    event?.type == EventType.ANNIVERSARY -> "Happy anniversary, $displayName!"
    event?.type == EventType.NAMEDAY -> "Happy name day, ${person.name}!"
    else -> "Happy ${title.lowercase()}, ${person.name}!"
}
