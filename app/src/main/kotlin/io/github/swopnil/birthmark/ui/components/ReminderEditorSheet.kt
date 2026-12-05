package io.github.swopnil.birthmark.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.swopnil.birthmark.core.model.PersonReminder
import java.time.LocalTime
import io.github.swopnil.birthmark.ui.format.reminderLeadLabel
import io.github.swopnil.birthmark.ui.format.reminderTimeLabel
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor

private val LeadOptions = listOf(0, 1, 2, 3, 7, 14, 30)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorSheet(
    reminders: List<PersonReminder>,
    onDismiss: () -> Unit,
    onSave: (List<PersonReminder>) -> Unit,
    defaultTime: LocalTime = LocalTime.of(9, 0),
) {
    val locale = LocalConfiguration.current.locales[0]
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var draft by remember(reminders) {
        mutableStateOf(
            reminders.sortedWith(compareBy({ it.daysBefore }, { it.hour }, { it.minute })),
        )
    }
    var editIndex by remember { mutableStateOf<Int?>(null) }

    fun updateReminder(index: Int, transform: (PersonReminder) -> PersonReminder) {
        draft = draft.mapIndexed { currentIndex, reminder ->
            if (currentIndex == index) transform(reminder) else reminder
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = "Reminder times",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose when BirthMark nudges you before the birthday.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            draft.forEachIndexed { index, reminder ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LocalBirthMarkCardColor.current,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                        ) {
                            Text(
                                text = reminderLeadLabel(reminder.daysBefore),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = reminderTimeLabel(reminder, locale),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { editIndex = index }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit reminder",
                            )
                        }
                        IconButton(
                            onClick = { draft = draft.filterIndexed { i, _ -> i != index } },
                            enabled = draft.size > 1,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove reminder",
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            TextButton(
                onClick = {
                    val daysBefore = LeadOptions.firstOrNull { option ->
                        draft.none { it.daysBefore == option }
                    } ?: 0
                    draft = (
                        draft + PersonReminder(
                            daysBefore = daysBefore,
                            hour = defaultTime.hour,
                            minute = defaultTime.minute,
                        )
                        ).sortedWith(compareBy({ it.daysBefore }, { it.hour }, { it.minute }))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add another reminder")
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    onSave(
                        draft
                            .distinctBy { Triple(it.daysBefore, it.hour, it.minute) }
                            .sortedWith(compareBy({ it.daysBefore }, { it.hour }, { it.minute })),
                    )
                    onDismiss()
                },
                enabled = draft.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text("Save reminders")
            }
        }
    }

    editIndex?.let { index ->
        draft.getOrNull(index)?.let { reminder ->
            ReminderEditDialog(
                reminder = reminder,
                onDismiss = { editIndex = null },
                onConfirm = { updated ->
                    updateReminder(index) { updated }
                    editIndex = null
                },
                onDelete = if (draft.size > 1) {
                    {
                        draft = draft.filterIndexed { i, _ -> i != index }
                        editIndex = null
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun ReminderEditDialog(
    reminder: PersonReminder,
    onDismiss: () -> Unit,
    onConfirm: (PersonReminder) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val locale = LocalConfiguration.current.locales[0]
    var daysBefore by remember(reminder) { mutableIntStateOf(reminder.daysBefore) }
    var hour by remember(reminder) { mutableIntStateOf(reminder.hour) }
    var minute by remember(reminder) { mutableIntStateOf(reminder.minute) }
    var leadMenuExpanded by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Edit reminder",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Choose when BirthMark nudges you before the birthday.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Box {
                    OutlinedButton(
                        onClick = { leadMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(reminderLeadLabel(daysBefore))
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = leadMenuExpanded,
                        onDismissRequest = { leadMenuExpanded = false },
                    ) {
                        LeadOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(reminderLeadLabel(option)) },
                                onClick = {
                                    daysBefore = option
                                    leadMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        reminderTimeLabel(
                            PersonReminder(
                                daysBefore = daysBefore,
                                hour = hour,
                                minute = minute,
                            ),
                            locale,
                        ),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Text("Remove")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                PersonReminder(
                                    daysBefore = daysBefore,
                                    hour = hour,
                                    minute = minute,
                                ),
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { selectedHour, selectedMinute ->
                hour = selectedHour
                minute = selectedMinute
                showTimePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Reminder time",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(16.dp))
                TimePicker(state = state)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                        Text("Set")
                    }
                }
            }
        }
    }
}
