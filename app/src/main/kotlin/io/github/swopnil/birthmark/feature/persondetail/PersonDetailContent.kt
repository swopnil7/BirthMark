package io.github.swopnil.birthmark.feature.persondetail

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.contacts.ContactPhone
import io.github.swopnil.birthmark.core.data.contacts.LinkedContact
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.ui.components.InitialsAvatar
import io.github.swopnil.birthmark.ui.components.ReminderEditorSheet
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor
import java.time.LocalDate
import io.github.swopnil.birthmark.ui.format.birthdayReminderSummary
import io.github.swopnil.birthmark.ui.format.rememberDateFormatters
import java.time.format.DateTimeFormatter
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonDetailContent(
    person: Person,
    next: PersonEventOccurrence?,
    linkedContact: LinkedContact?,
    activeCalendarIds: Set<String>,
    eventScope: EventScope,
    onReminderChange: (Boolean) -> Unit,
    onEditReminders: () -> Unit,
    onSaveBirthday: () -> Unit,
    onEdit: () -> Unit,
    onAddEvent: () -> Unit,
    onEditEvent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateFormatters = rememberDateFormatters()
    val locale = LocalConfiguration.current.locales[0]
    val calendar = CalendarSystems.byId(person.calendarId) ?: CalendarSystems.default
    val activeCalendars = CalendarSystems.active(activeCalendarIds)
    val secondaryCalendar = if (activeCalendars.size <= 1) {
        null
    } else if (calendar.id == CalendarSystems.gregorian.id) {
        activeCalendars.firstOrNull { it.id != calendar.id }
    } else {
        calendar
    }
    val birthdayToday = next?.isBirthday == true && next.next.daysUntil == 0L
    val birthdayMessage = if (birthdayToday) {
        "Happy birthday, ${person.name.trim()}!"
    } else {
        null
    }
    val birthdayActionLabel = when {
        linkedContact == null || person.birthday == null -> null
        linkedContact.birthday == null -> "Add birthday to contacts"
        else -> "Update contact birthday"
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 40.dp),
    ) {
        EventHero(
            person = person,
            entry = next,
            dateFormatter = dateFormatters.fullWithWeekday,
        )

        if (person.tags.isNotEmpty()) {
            SectionLabel(
                text = "Tags",
                modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                person.tags.forEach { tag ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        if (linkedContact != null) {
            SectionLabel(
                text = "Contact",
                modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp),
            )
            ContactCard(
                contact = linkedContact,
                birthdayMessage = birthdayMessage,
                birthdayActionLabel = birthdayActionLabel,
                onSaveBirthday = onSaveBirthday,
            )
        }

        val birthday = person.birthday
        if (birthday == null) {
            SectionLabel(
                text = "Birthday",
                modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp),
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onEdit),
                shape = RoundedCornerShape(20.dp),
                color = LocalBirthMarkCardColor.current,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "No birthday yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Tap to add one",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val birthdayAd = runCatching { calendar.toGregorian(birthday) }.getOrNull()
            val secondaryDate = secondaryCalendar?.let { secondary ->
                birthdayAd?.let {
                    runCatching { secondary.fromGregorian(it) }.getOrNull()
                }
            }
            val adDate = birthdayAd?.format(
                if (person.yearKnown) dateFormatters.full else dateFormatters.short,
            ) ?: "Outside ${CalendarSystems.gregorian.displayName} range"
            val secondaryValue = secondaryCalendar?.let { secondary ->
                secondaryDate?.let { date ->
                    val year = if (person.yearKnown) " ${date.year}" else ""
                    "${date.day} ${secondary.monthLabel(date)}$year"
                } ?: "Outside ${secondary.displayName} range"
            }

            SectionLabel(
                text = "The date",
                modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DateRow(
                    label = "AD · Gregorian",
                    value = adDate,
                    shape = if (secondaryCalendar != null && secondaryValue != null) {
                        DetailTopShape
                    } else {
                        DetailSingleShape
                    },
                    icon = Icons.Rounded.CalendarMonth,
                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                    iconContent = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (secondaryCalendar != null && secondaryValue != null) {
                    DateRow(
                        label = CalendarSystems.choiceLabel(secondaryCalendar),
                        value = secondaryValue,
                        shape = DetailBottomShape,
                        icon = Icons.Rounded.CalendarMonth,
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        iconContent = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        if (eventScope.includesOtherEvents) {
            SectionLabel(
                text = "Other events",
                modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp),
            )

            if (person.events.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LocalBirthMarkCardColor.current,
                ) {
                    Text(
                        text = "No anniversaries or other dates yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    person.events.forEach { event ->
                        EventRow(
                            event = event,
                            personName = person.name,
                            onClick = { onEditEvent(event.id) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            FilledTonalButton(
                onClick = onAddEvent,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add event")
            }
        }

        if (person.notes.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LocalBirthMarkCardColor.current,
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        text = "Notes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = person.notes,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }

        if (person.birthday != null) {
            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LocalBirthMarkCardColor.current,
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (person.remindMe) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = if (person.remindMe) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (person.remindMe) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = null,
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (person.remindMe) "Reminders on" else "Reminders off",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (person.remindMe) {
                                    birthdayReminderSummary(person.reminders, locale)
                                } else {
                                    "Birthday reminders off"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = person.remindMe,
                            onCheckedChange = onReminderChange,
                        )
                    }
                    if (person.remindMe) {
                        TextButton(
                            onClick = onEditReminders,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Edit reminder times")
                        }
                    }
                }
            }
        }
    }
}
