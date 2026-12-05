package io.github.swopnil.birthmark.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarMonth
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.eventOccurrences
import io.github.swopnil.birthmark.ui.components.ConnectedChoiceRow
import io.github.swopnil.birthmark.ui.components.InitialsAvatar
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.swopnil.birthmark.ui.format.rememberDateFormatters
import java.time.format.DateTimeFormatter
import org.koin.compose.viewmodel.koinViewModel

private data class CalendarMode(val label: String, val calendarId: String)

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = koinViewModel(),
) {
    val people by viewModel.people.collectAsStateWithLifecycle()
    val eventScope by viewModel.eventScope.collectAsStateWithLifecycle()
    val activeCalendarIds by viewModel.activeCalendarIds.collectAsStateWithLifecycle()
    val allCalendars = CalendarSystems.all
    val availableModes = remember(activeCalendarIds, allCalendars) {
        CalendarSystems.active(activeCalendarIds).map {
            CalendarMode(CalendarSystems.shortLabel(it), it.id)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val monthFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    }
    val dateFormatters = rememberDateFormatters()
    val today = remember { LocalDate.now() }

    var modeId by rememberSaveable { mutableStateOf(CalendarSystems.gregorian.id) }
    val mode = availableModes.firstOrNull { it.calendarId == modeId }
        ?: availableModes.first()
    val calendar = CalendarSystems.byId(mode.calendarId) ?: CalendarSystems.default
    val todayInCalendar = remember(calendar) { calendar.fromGregorian(today) }
    val yearRange = remember(calendar) { CalendarSystems.yearRange(calendar) }

    var year by remember {
        mutableIntStateOf(todayInCalendar.year.coerceIn(yearRange.first, yearRange.last))
    }
    var monthIndex by remember {
        mutableIntStateOf(
            calendar.monthOptions(todayInCalendar.year).indexOfFirst {
                it.month == todayInCalendar.month && it.leap == todayInCalendar.leapMonth
            }.coerceAtLeast(0),
        )
    }
    var selectedDay by remember { mutableStateOf<Int?>(todayInCalendar.day) }
    val safeYear = year.coerceIn(yearRange.first, yearRange.last)
    val monthOptions = remember(calendar.id, safeYear) { calendar.monthOptions(safeYear) }
    val safeMonthIndex = monthIndex.coerceIn(0, monthOptions.lastIndex.coerceAtLeast(0))
    val selectedMonth = monthOptions.getOrElse(safeMonthIndex) {
        CalendarMonth(
            month = todayInCalendar.month,
            leap = todayInCalendar.leapMonth,
            name = calendar.monthLabel(todayInCalendar),
        )
    }
    val daysInMonth = calendar.daysInMonth(
        safeYear,
        selectedMonth.month,
        selectedMonth.leap,
    )
    val validDays = remember(calendar.id, safeYear, selectedMonth) {
        calendar.validDaysInMonth(
            safeYear,
            selectedMonth.month,
            selectedMonth.leap,
        )
    }

    LaunchedEffect(calendar.id, safeYear, safeMonthIndex) {
        if (year != safeYear) year = safeYear
        if (monthIndex != safeMonthIndex) monthIndex = safeMonthIndex
        if (selectedDay != null && selectedDay !in validDays) {
            selectedDay = null
        }
    }

    val firstAdDate = remember(calendar.id, safeYear, selectedMonth, validDays) {
        calendar.toGregorian(
            CalendarDate(
                safeYear,
                selectedMonth.month,
                validDays.firstOrNull() ?: 1,
                selectedMonth.leap,
            ),
        )
    }
    val lastAdDate = remember(calendar.id, safeYear, selectedMonth, validDays) {
        calendar.toGregorian(
            CalendarDate(
                safeYear,
                selectedMonth.month,
                validDays.lastOrNull() ?: daysInMonth,
                selectedMonth.leap,
            ),
        )
    }
    val firstDayOffset = firstAdDate.dayOfWeek.value % 7
    val cells = remember(firstDayOffset, daysInMonth, validDays) {
        val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
        List(totalCells) { index ->
            val value = index - firstDayOffset + 1
            if (value in validDays) value else null
        }
    }

    val eventsByDay by produceState<Map<Int, List<PersonEventOccurrence>>>(
        emptyMap(),
        people,
        eventScope,
        calendar.id,
        safeYear,
        selectedMonth,
    ) {
        value = withContext(Dispatchers.Default) {
        people.flatMap { person ->
            person.eventOccurrences(firstAdDate.minusDays(1), eventScope).mapNotNull { occurrence ->
                val date = occurrence.next.date
                if (date.isBefore(firstAdDate) || date.isAfter(lastAdDate)) {
                    null
                } else {
                    val calendarDate = calendar.fromGregorian(date)
                    if (
                        calendarDate.year == safeYear &&
                        calendarDate.month == selectedMonth.month &&
                        calendarDate.leapMonth == selectedMonth.leap
                    ) {
                        calendarDate.day to occurrence
                    } else {
                        null
                    }
                }
            }
        }.groupBy({ it.first }, { it.second })
        }
    }
    val monthEventCount = eventsByDay.values.sumOf { it.size }

    val todayDay = if (
        todayInCalendar.year == safeYear &&
        todayInCalendar.month == selectedMonth.month &&
        todayInCalendar.leapMonth == selectedMonth.leap
    ) {
        todayInCalendar.day
    } else {
        null
    }

    fun goToPreviousMonth() {
        if (safeMonthIndex == 0) {
            if (safeYear > yearRange.first) {
                year = safeYear - 1
                monthIndex = calendar.monthOptions(safeYear - 1).lastIndex
            }
        } else {
            monthIndex = safeMonthIndex - 1
        }
        selectedDay = null
    }

    fun goToNextMonth() {
        if (safeMonthIndex == monthOptions.lastIndex) {
            if (safeYear < yearRange.last) {
                year = safeYear + 1
                monthIndex = 0
            }
        } else {
            monthIndex = safeMonthIndex + 1
        }
        selectedDay = null
    }

    fun switchMode(newMode: CalendarMode) {
        if (newMode.calendarId == calendar.id) {
            modeId = newMode.calendarId
            return
        }
        val target = CalendarSystems.byId(newMode.calendarId) ?: return
        val preferredDay = selectedDay
            ?: if (
                todayInCalendar.year == safeYear &&
                todayInCalendar.month == selectedMonth.month &&
                todayInCalendar.leapMonth == selectedMonth.leap
            ) {
                todayInCalendar.day
            } else {
                minOf(15, daysInMonth)
            }
        val anchorDay = validDays.minByOrNull { kotlin.math.abs(it - preferredDay) }
            ?: preferredDay
        val anchorAd = runCatching {
            calendar.toGregorian(
                CalendarDate(
                    safeYear,
                    selectedMonth.month,
                    anchorDay,
                    selectedMonth.leap,
                ),
            )
        }.getOrDefault(today)
        val targetDate = runCatching { target.fromGregorian(anchorAd) }
            .getOrElse { target.fromGregorian(today) }
        val targetRange = CalendarSystems.yearRange(target)
        val targetYear = targetDate.year.coerceIn(targetRange.first, targetRange.last)
        val targetOptions = target.monthOptions(targetYear)
        modeId = newMode.calendarId
        year = targetYear
        monthIndex = targetOptions.indexOfFirst {
            it.month == targetDate.month && it.leap == targetDate.leapMonth
        }.coerceAtLeast(0)
        selectedDay = null
    }

    LaunchedEffect(availableModes, modeId) {
        if (availableModes.none { it.calendarId == modeId }) {
            val target = availableModes.first()
            val targetCalendar = CalendarSystems.byId(target.calendarId)
                ?: CalendarSystems.default
            val targetDate = targetCalendar.fromGregorian(today)
            val targetRange = CalendarSystems.yearRange(targetCalendar)
            val targetYear = targetDate.year.coerceIn(targetRange.first, targetRange.last)
            val targetOptions = targetCalendar.monthOptions(targetYear)
            modeId = target.calendarId
            year = targetYear
            monthIndex = targetOptions.indexOfFirst {
                it.month == targetDate.month && it.leap == targetDate.leapMonth
            }.coerceAtLeast(0)
            selectedDay = targetDate.day
        }
    }

    val monthTitle = if (calendar.id == CalendarSystems.gregorian.id) {
        LocalDate.of(safeYear, selectedMonth.month, 1).format(monthFormatter)
    } else {
        "${selectedMonth.name} $safeYear"
    }
    val todayLabel = if (calendar.id == CalendarSystems.gregorian.id) {
        "Today is ${today.format(dateFormatters.short)}"
    } else {
        "Today is ${todayInCalendar.day} ${calendar.monthLabel(todayInCalendar)}"
    }

    val selectedDateLabel = selectedDay?.let { day ->
        if (calendar.id == CalendarSystems.gregorian.id) {
            LocalDate.of(safeYear, selectedMonth.month, day).format(dateFormatters.short)
        } else {
            "$day ${selectedMonth.name} $safeYear"
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 12.dp,
                bottom = 160.dp,
            ),
    ) {
        Text(
            text = "Calendar",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )

        Spacer(Modifier.height(14.dp))

        if (availableModes.size > 1) {
            ConnectedChoiceRow(
                options = availableModes,
                selected = mode,
                onSelected = ::switchMode,
                label = { it.label },
            )

            Spacer(Modifier.height(12.dp))
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = LocalBirthMarkCardColor.current,
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = ::goToPreviousMonth) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(onClick = ::goToNextMonth) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            DayCell(
                                day = day,
                                isToday = day != null && day == todayDay,
                                isSelected = day != null && day == selectedDay,
                                hasEvent = day != null && eventsByDay.containsKey(day),
                                modifier = Modifier.weight(1f),
                                onClick = { day?.let { selectedDay = it } },
                            )
                        }
                    }
                }

                Text(
                    text = when (monthEventCount) {
                        0 -> "No events this month"
                        1 -> "1 event this month"
                        else -> "$monthEventCount events this month"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        SelectedDayCard(
            selectedDateLabel = selectedDateLabel,
            events = selectedDay?.let { eventsByDay[it] }.orEmpty(),
            shortDateFormatter = dateFormatters.short,
        )
    }
}

@Composable
private fun DayCell(
    day: Int?,
    isToday: Boolean,
    isSelected: Boolean,
    hasEvent: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (day != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        },
                    )
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = day.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                if (hasEvent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayCard(
    selectedDateLabel: String?,
    events: List<PersonEventOccurrence>,
    shortDateFormatter: DateTimeFormatter,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = LocalBirthMarkCardColor.current,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = selectedDateLabel ?: "Pick a day",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            if (events.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Nothing scheduled",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "A free square on the calendar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                events.forEachIndexed { index, entry ->
                    if (index > 0) {
                        Spacer(Modifier.height(12.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InitialsAvatar(
                            name = entry.person.name,
                            size = 42.dp,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            contactId = entry.person.contactId,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append(entry.eventLabel)
                                    entry.ageLabel()?.let {
                                        append(" · ")
                                        append(it)
                                    }
                                    append(" · ")
                                    append(entry.next.date.format(shortDateFormatter))
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
