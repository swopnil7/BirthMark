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

@Composable
internal fun TodayHero(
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
internal fun EmptyTodayCard(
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
