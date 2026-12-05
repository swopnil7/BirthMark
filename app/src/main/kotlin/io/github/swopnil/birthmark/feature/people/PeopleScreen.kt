package io.github.swopnil.birthmark.feature.people

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.model.PeopleEventFilter
import io.github.swopnil.birthmark.core.model.PeopleSort
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.Relationship
import io.github.swopnil.birthmark.ui.components.InitialsAvatar
import io.github.swopnil.birthmark.ui.components.SectionHeader
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor
import org.koin.compose.viewmodel.koinViewModel

private val PeopleTopShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 4.dp,
    bottomEnd = 4.dp,
)
private val PeopleBottomShape = RoundedCornerShape(
    topStart = 4.dp,
    topEnd = 4.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)
private val PeopleMiddleShape = RoundedCornerShape(4.dp)
private val PeopleSingleShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PeopleScreen(
    onAddEvent: () -> Unit,
    onPersonClick: (Long) -> Unit,
    viewModel: PeopleViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var showSortMenu by rememberSaveable { mutableStateOf(false) }
    var showFiltersSheet by rememberSaveable { mutableStateOf(false) }
    val activeFilterCount = listOfNotNull(
        state.relationshipFilter,
        state.eventFilter,
        state.tagFilter,
    ).size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 12.dp,
            bottom = 160.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Column(Modifier.padding(bottom = 2.dp)) {
                Text(
                    text = "People",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search people") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LocalBirthMarkCardColor.current,
                        unfocusedContainerColor = LocalBirthMarkCardColor.current,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        FilledTonalButton(
                            onClick = { showSortMenu = true },
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sort: ${state.sort.label}")
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                        ) {
                            PeopleSort.entries.forEach { option ->
                                FilterMenuItem(
                                    label = option.label,
                                    selected = option == state.sort,
                                    onClick = {
                                        viewModel.onSortChange(option)
                                        showSortMenu = false
                                    },
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { showFiltersSheet = true },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (activeFilterCount > 0) {
                                "Filters · $activeFilterCount"
                            } else {
                                "Filters"
                            },
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = when {
                    state.totalPeople == 0 -> "Your circle"
                    state.hasActiveFilters -> "Results"
                    else -> "All people"
                },
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        when {
            state.totalPeople == 0 -> {
                item {
                    EmptyPeopleCard(onAddEvent = onAddEvent)
                }
            }

            state.people.isEmpty() -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = LocalBirthMarkCardColor.current,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "No one matches",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Try clearing a filter or searching for something else.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            TextButton(onClick = viewModel::clearFilters) {
                                Text("Clear filters")
                            }
                        }
                    }
                }
            }

            else -> {
                itemsIndexed(
                    items = state.people,
                    key = { _, entry -> entry.person.id },
                    contentType = { _, _ -> "person" },
                ) { index, entry ->
                    PersonRow(
                        entry = entry,
                        shape = when {
                            state.people.size == 1 -> PeopleSingleShape
                            index == 0 -> PeopleTopShape
                            index == state.people.lastIndex -> PeopleBottomShape
                            else -> PeopleMiddleShape
                        },
                        containerColor = when (index % 3) {
                            0 -> MaterialTheme.colorScheme.primaryContainer
                            1 -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.tertiaryContainer
                        },
                        contentColor = when (index % 3) {
                            0 -> MaterialTheme.colorScheme.onPrimaryContainer
                            1 -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        onClick = { onPersonClick(entry.person.id) },
                    )
                }
            }
        }
    }

    if (showFiltersSheet) {
        PeopleFiltersSheet(
            state = state,
            onDismiss = { showFiltersSheet = false },
            onRelationshipChange = viewModel::onRelationshipFilterChange,
            onEventChange = viewModel::onEventFilterChange,
            onTagChange = viewModel::onTagFilterChange,
            onClearFilters = viewModel::clearFilters,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PeopleFiltersSheet(
    state: PeopleUiState,
    onDismiss: () -> Unit,
    onRelationshipChange: (Relationship?) -> Unit,
    onEventChange: (PeopleEventFilter?) -> Unit,
    onTagChange: (String?) -> Unit,
    onClearFilters: () -> Unit,
) {
    val activeFilterCount = listOfNotNull(
        state.relationshipFilter,
        state.eventFilter,
        state.tagFilter,
    ).size
    val relationshipOptions = listOf("All") + Relationship.entries.map { it.label }
    val relationshipIndex = state.relationshipFilter
        ?.let { Relationship.entries.indexOf(it) + 1 }
        ?: 0
    val eventOptions = listOf("All") + PeopleEventFilter.entries.map { it.label }
    val eventIndex = state.eventFilter
        ?.let { PeopleEventFilter.entries.indexOf(it) + 1 }
        ?: 0
    val tagOptions = listOf("All") + state.allTags
    val tagIndex = state.tagFilter
        ?.let { selected -> tagOptions.indexOfFirst { it.equals(selected, ignoreCase = true) } }
        ?.takeIf { it >= 0 }
        ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Filters",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (state.eventFilterAvailable) {
                    "Narrow the list by relationship, event, or tag."
                } else {
                    "Narrow the list by relationship or tag."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))

            FilterChipGroup(
                title = "Relationship",
                options = relationshipOptions,
                selectedIndex = relationshipIndex,
                onSelected = { index ->
                    onRelationshipChange(
                        if (index == 0) null else Relationship.entries[index - 1],
                    )
                },
            )

            if (state.eventFilterAvailable) {
                Spacer(Modifier.height(16.dp))
                FilterChipGroup(
                    title = "Event",
                    options = eventOptions,
                    selectedIndex = eventIndex,
                    onSelected = { index ->
                        onEventChange(
                            if (index == 0) null else PeopleEventFilter.entries[index - 1],
                        )
                    },
                )
            }

            if (state.allTags.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                FilterChipGroup(
                    title = "Tag",
                    options = tagOptions,
                    selectedIndex = tagIndex,
                    onSelected = { index ->
                        onTagChange(if (index == 0) null else state.allTags[index - 1])
                    },
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onClearFilters,
                    enabled = activeFilterCount > 0,
                ) {
                    Text("Clear all")
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilterChipGroup(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            FilterChip(
                selected = selectedIndex == index,
                onClick = { onSelected(index) },
                label = { Text(label) },
                leadingIcon = if (selectedIndex == index) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    null
                },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.filterChipColors(),
            )
        }
    }
}

@Composable
private fun FilterMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun EmptyPeopleCard(onAddEvent: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = LocalBirthMarkCardColor.current,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "No one here yet",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Add a birthday or another date and BirthMark will keep the countdown.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAddEvent, shape = RoundedCornerShape(18.dp)) {
                Text("Add someone")
            }
        }
    }
}

@Composable
private fun PersonRow(
    entry: PersonListItem,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    val person = entry.person
    val occurrence = entry.next
    val next = occurrence?.next
    val subtitle = remember(occurrence) {
        if (occurrence == null) {
            "No dates yet"
        } else {
            buildString {
                append(occurrence.eventLabel)
                append(" · ")
                append(occurrence.dateLabel())
                occurrence.ageLabel()?.let {
                    append(" · ")
                    append(it)
                }
            }
        }
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = LocalBirthMarkCardColor.current,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(
                name = person.name,
                size = 46.dp,
                containerColor = containerColor,
                contentColor = contentColor,
                contactId = person.contactId,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = occurrence?.displayName ?: person.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (next != null) {
                Surface(
                    shape = CircleShape,
                    color = if (next.daysUntil == 0L) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = if (next.daysUntil == 0L) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                ) {
                    Text(
                        text = if (next.daysUntil == 0L) "Today" else "${next.daysUntil}d",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun PersonEventOccurrence.dateLabel(): String {
    val calendar = CalendarSystems.byId(calendarId) ?: CalendarSystems.default
    val date = calendarDate
    val monthName = calendar.monthLabel(date)
    val yearSuffix = if (yearKnown) {
        if (calendar.id == CalendarSystems.gregorian.id) {
            " ${date.year}"
        } else {
            " ${date.year} ${CalendarSystems.shortLabel(calendar)}"
        }
    } else {
        ""
    }
    return "${date.day} $monthName$yearSuffix"
}
