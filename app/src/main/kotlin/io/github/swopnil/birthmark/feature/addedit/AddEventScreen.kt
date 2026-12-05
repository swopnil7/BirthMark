package io.github.swopnil.birthmark.feature.addedit

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Relationship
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
import io.github.swopnil.birthmark.ui.components.ReminderEditorSheet
import io.github.swopnil.birthmark.ui.format.birthdayReminderSummary
import io.github.swopnil.birthmark.ui.format.rememberDateFormatters
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddEventScreen(
    onBack: () -> Unit,
    personId: Long? = null,
    viewModel: AddEventViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    val isEditing = personId != null
    val primaryDateTypes = if (state.eventScope == EventScope.BIRTHDAYS_ONLY) {
        listOf(null)
    } else {
        listOf(null) + EventType.entries
    }

    LaunchedEffect(personId) {
        viewModel.load(personId)
    }
    val dateFormatters = rememberDateFormatters()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showReminderEditor by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val contactPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                viewModel.openContactPicker()
            } else {
                viewModel.onContactPermissionDenied()
            }
        },
    )
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                viewModel.onRemindMeChange(true)
            } else {
                Toast.makeText(
                    context,
                    "Notification permission is needed for reminders",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        },
    )
    fun onReminderToggle(enabled: Boolean) {
        if (!enabled) {
            viewModel.onRemindMeChange(false)
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onRemindMeChange(true)
        }
    }
    fun openContactPicker() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.openContactPicker()
        } else {
            contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val calendar = state.selectedCalendar
    val dateLabel = EditorDate.label(
        date = state.birthday,
        calendar = calendar,
        yearKnown = state.yearKnown,
        formatters = dateFormatters,
        gregorianWithoutYearUsesShortDate = true,
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit person" else "New person",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
        ) {
            EditorFieldLabel("Event type")
            ConnectedChoiceRow(
                options = primaryDateTypes,
                selected = state.primaryType,
                onSelected = viewModel::onPrimaryTypeChange,
                label = { it?.shortLabel ?: "Birthday" },
            )

            Spacer(Modifier.height(20.dp))

            EditorFieldLabel(if (state.primaryType == EventType.ANNIVERSARY) "First person" else "Name")
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("e.g. Bonnie") },
                leadingIcon = {
                    Icon(Icons.Rounded.Person, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
            )

            if (state.primaryType == EventType.ANNIVERSARY) {
                Spacer(Modifier.height(20.dp))

                EditorFieldLabel("Second person")
                OutlinedTextField(
                    value = state.primaryPartnerName,
                    onValueChange = viewModel::onPrimaryPartnerNameChange,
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

            ContactLinkCard(
                linkedName = state.contactDisplayName,
                onClick = ::openContactPicker,
                onUnlink = viewModel::unlinkContact,
            )

            Spacer(Modifier.height(20.dp))

            EditorFieldLabel("Relationship")
            ConnectedChoiceRow(
                options = Relationship.entries,
                selected = state.relationship,
                onSelected = viewModel::onRelationshipChange,
                label = { it.label },
            )

            Spacer(Modifier.height(20.dp))

            EditorFieldLabel("Tags")
            OutlinedTextField(
                value = state.tagsText,
                onValueChange = viewModel::onTagsChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("e.g. close friend, work, school") },
                supportingText = { Text("Separate tags with commas") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
            )

            Spacer(Modifier.height(20.dp))

            if (state.primaryType != null) {
                EditorFieldLabel("Label")
                OutlinedTextField(
                    value = state.primaryTitle,
                    onValueChange = viewModel::onPrimaryTitleChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            when (state.primaryType) {
                                EventType.ANNIVERSARY -> "e.g. Wedding anniversary"
                                EventType.NAMEDAY -> "e.g. Feast of St. Nicholas"
                                EventType.MEMORIAL -> "e.g. In memory"
                                EventType.OTHER -> "e.g. Graduation"
                                null -> ""
                            },
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                )

                Spacer(Modifier.height(20.dp))
            }

            EditorCalendarSection(
                activeCalendarIds = state.activeCalendarIds,
                selectedCalendarId = state.calendarId,
                onSelected = viewModel::onCalendarChange,
            )

            EditorFieldLabel(if (state.primaryType == null) "Birthday" else "Event date")
            EditorDateCard(
                label = dateLabel,
                hint = if (state.primaryType == null) {
                    "Tap to change the date"
                } else {
                    "Tap to change the event date"
                },
                onClick = { showDatePicker = true },
            )

            Spacer(Modifier.height(12.dp))

            EditorYearCard(
                checked = state.yearKnown,
                title = if (state.primaryType == null) "Include birth year" else "Include event year",
                subtitle = if (state.primaryType == null) {
                    "Show the age and full date"
                } else {
                    "Show how many years it has been"
                },
                onCheckedChange = viewModel::onYearKnownChange,
            )

            Spacer(Modifier.height(20.dp))

            EditorFieldLabel("Notes")
            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::onNotesChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Gift ideas, favourite cake, anything") },
                minLines = 3,
                shape = RoundedCornerShape(20.dp),
            )

            Spacer(Modifier.height(20.dp))

            EditorReminderCard(
                checked = state.remindMe,
                title = "Remind me",
                subtitle = if (state.primaryType == null) {
                    birthdayReminderSummary(state.reminders, locale)
                } else {
                    "9:00 AM on the event day"
                },
                onCheckedChange = ::onReminderToggle,
                showEditAction = state.primaryType == null && state.remindMe,
                onEditAction = { showReminderEditor = true },
            )

            state.error?.let { error ->
                EditorErrorText(error)
            }

            EditorSaveButton(
                isSaving = state.isSaving,
                idleLabel = if (isEditing) "Save changes" else "Save person",
                enabled = state.name.isNotBlank() && !state.isSaving,
                onClick = { viewModel.save(onBack) },
            )
        }
    }

    EditorDatePicker(
        visible = showDatePicker,
        calendar = calendar,
        initialDate = state.birthday,
        onDismiss = { showDatePicker = false },
        onDateSelected = { date ->
            viewModel.onDateChange(date)
            showDatePicker = false
        },
    )

    if (state.contactPickerVisible) {
        ContactPickerSheet(
            query = state.contactQuery,
            contacts = state.contactResults,
            isLoading = state.isLoadingContacts,
            onQueryChange = viewModel::onContactQueryChange,
            onContactSelected = viewModel::selectContact,
            onDismiss = viewModel::dismissContactPicker,
        )
    }

    if (showReminderEditor) {
        ReminderEditorSheet(
            reminders = state.reminders,
            defaultTime = state.defaultReminderTime,
            onDismiss = { showReminderEditor = false },
            onSave = viewModel::onRemindersChange,
        )
    }
}
