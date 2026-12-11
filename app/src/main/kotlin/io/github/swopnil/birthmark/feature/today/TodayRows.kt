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
internal fun UpcomingRow(
    entry: PersonEventOccurrence,
    dateFormatter: DateTimeFormatter,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
) {
    val person = entry.person
    val next = entry.next
    val subtitle = remember(entry, dateFormatter) {
        val calendar = CalendarSystems.byId(entry.calendarId) ?: CalendarSystems.default
        val dateLabel = if (calendar.id == CalendarSystems.gregorian.id) {
            entry.next.date.format(dateFormatter)
        } else {
            "${entry.next.calendarDate.day} ${calendar.monthLabel(entry.next.calendarDate)}"
        }
        buildString {
            append(entry.eventLabel)
            append(" · ")
            append(dateLabel)
            entry.ageLabel()?.let {
                append(" · ")
                append(it)
            }
        }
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
                    text = subtitle,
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
internal fun MonthSummary(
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


internal fun PersonEventOccurrence.todayStatus(): String = when {
    isBirthday -> next.age?.let { "Turns $it today" } ?: "Birthday today"
    isMemorial -> "Remembering today"
    event?.type == EventType.ANNIVERSARY ->
        next.age?.let { "$it years today" } ?: "Anniversary today"
    event?.type == EventType.NAMEDAY -> "Name day today"
    else -> "Event today"
}

internal fun PersonEventOccurrence.shareText(): String = when {
    isBirthday -> "Happy birthday, ${person.name}!"
    isMemorial -> "Thinking of you today, ${person.name}."
    event?.type == EventType.ANNIVERSARY -> "Happy anniversary, $displayName!"
    event?.type == EventType.NAMEDAY -> "Happy name day, ${person.name}!"
    else -> "Happy ${title.lowercase()}, ${person.name}!"
}
