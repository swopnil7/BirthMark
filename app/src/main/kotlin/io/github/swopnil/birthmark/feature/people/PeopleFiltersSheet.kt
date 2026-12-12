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
import androidx.compose.material3.Switch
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


@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PeopleFiltersSheet(
    state: PeopleUiState,
    onDismiss: () -> Unit,
    onRelationshipChange: (Relationship?) -> Unit,
    onEventChange: (PeopleEventFilter?) -> Unit,
    onTagChange: (String?) -> Unit,
    onFavoritesOnlyChange: (Boolean) -> Unit,
    onClearFilters: () -> Unit,
) {
    val activeFilterCount = listOfNotNull(
        state.relationshipFilter,
        state.eventFilter,
        state.tagFilter,
    ).size + if (state.favoritesOnly) 1 else 0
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Favorites only",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Star a person on their profile to pin them here",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = state.favoritesOnly,
                    onCheckedChange = onFavoritesOnlyChange,
                )
            }

            Spacer(Modifier.height(16.dp))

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
