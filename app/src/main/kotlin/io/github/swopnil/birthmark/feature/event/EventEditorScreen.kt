package io.github.swopnil.birthmark.feature.event

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.feature.editor.EditorCalendarSection
import io.github.swopnil.birthmark.feature.editor.EditorDate
import io.github.swopnil.birthmark.feature.editor.EditorDateCard
import io.github.swopnil.birthmark.feature.editor.EditorDatePicker
import io.github.swopnil.birthmark.feature.editor.EditorErrorText
import io.github.swopnil.birthmark.feature.editor.EditorFieldLabel
import io.github.swopnil.birthmark.feature.editor.EditorReminderCard
import io.github.swopnil.birthmark.feature.editor.EditorSaveButton
import io.github.swopnil.birthmark.feature.editor.EditorYearCard
import io.github.swopnil.birthmark.ui.components.ConnectedChoiceRow
import io.github.swopnil.birthmark.ui.format.rememberDateFormatters
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EventEditorScreen(
    personId: Long,
    eventId: String?,
    onBack: () -> Unit,
    viewModel: EventEditorViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(personId, eventId) {
        viewModel.load(personId, eventId)
    }

    val calendar = state.selectedCalendar
    val dateFormatters = rememberDateFormatters()
    val dateLabel = EditorDate.label(
        date = state.date,
        calendar = calendar,
        yearKnown = state.yearKnown,
        formatters = dateFormatters,
        gregorianWithoutYearUsesShortDate = false,
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditing) "Edit event" else "New event",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.isEditing) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete event")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        if (state.loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator(
                    modifier = Modifier.size(36.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
        ) {
            if (state.personName.isNotBlank()) {
                Text(
                    text = "For ${state.personName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 16.dp),
                )
            }

            if (state.eventScope.includesOtherEvents) {
                EditorFieldLabel("Event type")
                ConnectedChoiceRow(
                    options = EventType.entries,
                    selected = state.type,
                    onSelected = viewModel::onTypeChange,
                    label = { it.shortLabel },
                )

                Spacer(Modifier.height(20.dp))
            }

            EditorFieldLabel("Label")
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        when (state.type) {
                            EventType.ANNIVERSARY -> "e.g. Wedding anniversary"
                            EventType.NAMEDAY -> "e.g. Baptism name day"
                            EventType.MEMORIAL -> "e.g. Remembrance day"
                            EventType.OTHER -> "e.g. Graduation"
                        },
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
            )

            if (state.type == EventType.ANNIVERSARY) {
                Spacer(Modifier.height(20.dp))

                EditorFieldLabel("Second person")
                OutlinedTextField(
                    value = state.partnerName,
                    onValueChange = viewModel::onPartnerNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Clyde") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Person, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                )
            }

            Spacer(Modifier.height(20.dp))

            EditorCalendarSection(
                activeCalendarIds = state.activeCalendarIds,
                selectedCalendarId = state.calendarId,
                onSelected = viewModel::onCalendarChange,
            )

            EditorFieldLabel("Date")
            EditorDateCard(
                label = dateLabel,
                hint = "Tap to change the date",
                onClick = { showDatePicker = true },
            )

            Spacer(Modifier.height(12.dp))

            EditorYearCard(
                checked = state.yearKnown,
                title = "Include year",
                subtitle = "Show how many years it has been",
                onCheckedChange = viewModel::onYearKnownChange,
            )

            Spacer(Modifier.height(20.dp))

            EditorReminderCard(
                checked = state.remindMe,
                title = "Remind me",
                subtitle = "9:00 AM on the day",
                onCheckedChange = viewModel::onRemindMeChange,
                showEditAction = false,
                onEditAction = {},
            )

            state.error?.let { error ->
                EditorErrorText(error)
            }

            EditorSaveButton(
                isSaving = state.isSaving,
                idleLabel = if (state.isEditing) "Save event" else "Add event",
                enabled = !state.isSaving,
                onClick = { viewModel.save(onBack) },
            )
        }
    }

    EditorDatePicker(
        visible = showDatePicker,
        calendar = calendar,
        initialDate = state.date,
        onDismiss = { showDatePicker = false },
        onDateSelected = { date ->
            viewModel.onDateChange(date)
            showDatePicker = false
        },
    )

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete event?") },
            text = {
                Text(
                    "This removes this event from ${state.personName}. " +
                        "The person and their other dates stay, and you can undo this right after.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.delete(onBack)
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
