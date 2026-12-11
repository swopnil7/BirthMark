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

@Composable
internal fun ContactCard(
    contact: LinkedContact,
    birthdayMessage: String?,
    birthdayActionLabel: String?,
    onSaveBirthday: () -> Unit,
) {
    val context = LocalContext.current
    var selectedKey by rememberSaveable(contact.name) { mutableStateOf<String?>(null) }
    var showNumberMenu by remember { mutableStateOf(false) }
    val selectedPhone = contact.phones.firstOrNull { it.key == selectedKey }
        ?: contact.phones.firstOrNull()
    val writeContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onSaveBirthday()
        } else {
            Toast.makeText(
                context,
                "Contacts permission is needed to save the birthday",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun launch(intent: Intent, unavailableMessage: String) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, unavailableMessage, Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = LocalBirthMarkCardColor.current,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Contacts, contentDescription = null)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = contact.name.ifBlank { "Linked contact" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (selectedPhone == null) {
                        Text(
                            text = "No phone number saved in contacts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        enabled = contact.phones.size > 1,
                                        onClick = { showNumberMenu = true },
                                    )
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = selectedPhone.number,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (contact.phones.size > 1) {
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = "Choose phone number",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showNumberMenu,
                                onDismissRequest = { showNumberMenu = false },
                            ) {
                                contact.phones.forEach { phone ->
                                    DropdownMenuItem(
                                        text = { Text(phone.number) },
                                        onClick = {
                                            selectedKey = phone.key
                                            showNumberMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedPhone != null) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ContactActionButton(
                        label = "Call",
                        icon = Icons.Rounded.Call,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            launch(
                                Intent(
                                    Intent.ACTION_DIAL,
                                    Uri.fromParts("tel", selectedPhone.number, null),
                                ),
                                "No phone app found",
                            )
                        },
                    )
                    ContactActionButton(
                        label = "WhatsApp",
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val digits = (selectedPhone.normalizedNumber ?: selectedPhone.number)
                                .filter(Char::isDigit)
                            if (digits.length < 5) {
                                Toast.makeText(
                                    context,
                                    "This number can't be used for WhatsApp",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                val text = birthdayMessage
                                    ?.let { "?text=${Uri.encode(it)}" }
                                    .orEmpty()
                                launch(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://wa.me/$digits$text"),
                                    ),
                                    "WhatsApp isn't installed",
                                )
                            }
                        },
                    )
                    ContactActionButton(
                        label = "Text",
                        icon = Icons.Rounded.Sms,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.fromParts("smsto", selectedPhone.number, null),
                            )
                            birthdayMessage?.let {
                                intent.putExtra("sms_body", it)
                                intent.putExtra(Intent.EXTRA_TEXT, it)
                            }
                            launch(intent, "No messaging app found")
                        },
                    )
                }
            }

            if (birthdayActionLabel != null) {
                Spacer(Modifier.height(if (selectedPhone == null) 12.dp else 8.dp))
                TextButton(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.WRITE_CONTACTS,
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            onSaveBirthday()
                        } else {
                            writeContactsLauncher.launch(Manifest.permission.WRITE_CONTACTS)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(birthdayActionLabel)
                }
            }
        }
    }
}

@Composable
internal fun ContactActionButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun EventHero(
    person: Person,
    entry: PersonEventOccurrence?,
    dateFormatter: DateTimeFormatter,
) {
    val colorScheme = MaterialTheme.colorScheme
    val gradient = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer,
            colorScheme.tertiaryContainer,
            colorScheme.secondaryContainer,
        ),
    )
    val next = entry?.next
    val isToday = next?.daysUntil == 0L
    val nextDate = next?.date ?: LocalDate.now()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(gradient),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val spots = listOf(
                0.90f to 0.16f,
                0.76f to 0.72f,
                0.58f to 0.28f,
                0.98f to 0.54f,
            )
            spots.forEachIndexed { index, (x, y) ->
                drawCircle(
                    color = colorScheme.onPrimaryContainer.copy(
                        alpha = if (index % 2 == 0) 0.10f else 0.06f,
                    ),
                    radius = (18 + index * 8).dp.toPx(),
                    center = Offset(size.width * x, size.height * y),
                )
            }
        }

        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(
                    name = person.name,
                    size = 68.dp,
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    contactId = person.contactId,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = entry?.displayName ?: person.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surface.copy(alpha = 0.72f),
                        contentColor = colorScheme.onSurface,
                    ) {
                        Text(
                            text = person.relationship.label,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = when {
                    entry == null -> "NO DATES YET"
                    isToday && entry.isBirthday -> "TODAY'S BIRTHDAY"
                    isToday -> "TODAY · ${entry.eventLabel.uppercase()}"
                    entry.isBirthday -> "NEXT BIRTHDAY"
                    else -> "NEXT ${entry.eventLabel.uppercase()}"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = when {
                        entry == null -> "—"
                        isToday -> "Today"
                        else -> "${next?.daysUntil ?: 0}"
                    },
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onPrimaryContainer,
                )
                if (entry != null && !isToday) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "days to go",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = when {
                    entry == null -> "Add a birthday or an event to start the countdown."
                    entry.isBirthday && next?.age != null ->
                        "${nextDate.format(dateFormatter)} · turns ${next.age}"
                    entry.next.age != null ->
                        "${nextDate.format(dateFormatter)} · ${entry.next.age} years"
                    else -> nextDate.format(dateFormatter)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
            )
        }
    }
}

@Composable
internal fun EventRow(
    event: PersonEvent,
    personName: String,
    onClick: () -> Unit,
) {
    val calendar = CalendarSystems.byId(event.calendarId) ?: CalendarSystems.default
    val dateFormatters = rememberDateFormatters()
    val date = event.date
    val monthName = calendar.monthLabel(date)
    val yearText = if (event.yearKnown) " ${date.year}" else ""
    val calendarText = when {
        !event.yearKnown -> "${date.day} $monthName"
        calendar.id == CalendarSystems.gregorian.id ->
            runCatching { calendar.toGregorian(date).format(dateFormatters.full) }
                .getOrDefault("$monthName $yearText")
        else -> "${date.day} $monthName$yearText ${calendar.shortLabel}"
    }
    val title = if (event.type == EventType.ANNIVERSARY && event.partnerName.isNotBlank()) {
        "${personName.trim()} & ${event.partnerName.trim()}"
    } else {
        event.displayTitle()
    }
    val subtitleLabel = if (event.type == EventType.ANNIVERSARY) {
        event.displayTitle()
    } else {
        event.type.label
    }
    val (icon, container, content) = when (event.type) {
        EventType.ANNIVERSARY -> Triple(
            Icons.Rounded.Celebration,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        EventType.NAMEDAY -> Triple(
            Icons.Rounded.Star,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        EventType.MEMORIAL -> Triple(
            Icons.Rounded.Favorite,
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        EventType.OTHER -> Triple(
            Icons.Rounded.Event,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = LocalBirthMarkCardColor.current,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = container,
                contentColor = content,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = buildString {
                        append(subtitleLabel)
                        append(" · ")
                        append(calendarText)
                    },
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
}

@Composable
internal fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

@Composable
internal fun DateRow(
    label: String,
    value: String,
    shape: androidx.compose.ui.graphics.Shape,
    icon: ImageVector,
    iconContainer: Color,
    iconContent: Color,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
        shape = shape,
        color = LocalBirthMarkCardColor.current,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = iconContainer,
                contentColor = iconContent,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
