package io.github.swopnil.birthmark.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarSystem
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor
import kotlin.math.abs

private const val MonthColumns = 4
private val WheelItemHeight = 44.dp
private const val WheelVisibleItems = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDatePickerDialog(
    calendar: CalendarSystem,
    initialDate: CalendarDate,
    yearRange: IntRange,
    onDismiss: () -> Unit,
    onConfirm: (CalendarDate) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var year by remember {
        mutableIntStateOf(initialDate.year.coerceIn(yearRange.first, yearRange.last))
    }
    val monthOptions = calendar.monthOptions(year)
    var month by remember {
        mutableStateOf(
            monthOptions.firstOrNull {
                it.month == initialDate.month && it.leap == initialDate.leapMonth
            } ?: monthOptions.firstOrNull { it.month == initialDate.month }
                ?: monthOptions.first(),
        )
    }
    var day by remember { mutableIntStateOf(initialDate.day) }
    var showYearWheel by remember { mutableStateOf(false) }
    val today = remember(calendar) { runCatching { calendar.today() }.getOrNull() }
    val safeMonth = monthOptions.firstOrNull { it == month }
        ?: monthOptions.firstOrNull { it.month == month.month }
        ?: monthOptions.first()
    val validDays = calendar.validDaysInMonth(year, safeMonth.month, safeMonth.leap)
    val selectedDay = if (day in validDays) day else validDays.firstOrNull() ?: 1
    val todayDay = today?.takeIf {
        it.year == year && it.month == safeMonth.month && it.leapMonth == safeMonth.leap
    }?.day

    LaunchedEffect(year, safeMonth) {
        if (month != safeMonth) month = safeMonth
        if (day !in validDays) day = validDays.firstOrNull() ?: 1
    }

    fun selectToday() {
        val current = today ?: return
        val targetYear = current.year.coerceIn(yearRange.first, yearRange.last)
        val targetOptions = calendar.monthOptions(targetYear)
        val targetMonth = targetOptions.firstOrNull {
            it.month == current.month && it.leap == current.leapMonth
        } ?: targetOptions.firstOrNull { it.month == current.month }
            ?: targetOptions.first()
        year = targetYear
        month = targetMonth
        day = current.day
    }

    if (showYearWheel) {
        YearWheelDialog(
            calendar = calendar,
            initialYear = year,
            yearRange = yearRange,
            onDismiss = { showYearWheel = false },
            onYearSelected = { year = it },
        )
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
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Choose a date",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = calendar.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = LocalBirthMarkCardColor.current,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Selected date",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "$selectedDay ${safeMonth.name} $year",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = calendar.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { if (year > yearRange.first) year -= 1 },
                    enabled = year > yearRange.first,
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year")
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showYearWheel = true },
                    shape = RoundedCornerShape(50),
                    color = LocalBirthMarkCardColor.current,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$year ${calendar.shortLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Choose year",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = { if (year < yearRange.last) year += 1 },
                    enabled = year < yearRange.last,
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year")
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                monthOptions.chunked(MonthColumns).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowOptions.forEach { option ->
                            MonthChip(
                                label = option.name,
                                selected = month == option,
                                onClick = { month = option },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(MonthColumns - rowOptions.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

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

            val firstAdDate = calendar.toGregorian(
                CalendarDate(
                    year,
                    safeMonth.month,
                    validDays.firstOrNull() ?: 1,
                    safeMonth.leap,
                ),
            )
            val offset = firstAdDate.dayOfWeek.value % 7
            val daysInMonth = calendar.daysInMonth(year, safeMonth.month, safeMonth.leap)
            val totalCells = ((offset + daysInMonth + 6) / 7) * 7
            val cells = List(totalCells) { index ->
                val value = index - offset + 1
                if (value in validDays) value else null
            }

            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { value ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .padding(1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (value != null) {
                                val isSelected = value == selectedDay
                                val isToday = value == todayDay
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = CircleShape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { day = value },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = value.toString(),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = ::selectToday,
                    enabled = today != null,
                ) {
                    Text("Today")
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        onConfirm(
                            CalendarDate(
                                year = year,
                                month = safeMonth.month,
                                day = selectedDay,
                                leapMonth = safeMonth.leap,
                            ),
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("Set date")
                }
            }
        }
    }
}

@Composable
private fun MonthChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 12.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun YearWheelDialog(
    calendar: CalendarSystem,
    initialYear: Int,
    yearRange: IntRange,
    onDismiss: () -> Unit,
    onYearSelected: (Int) -> Unit,
) {
    val itemCount = yearRange.last - yearRange.first + 1
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (initialYear - yearRange.first)
            .coerceIn(0, itemCount - 1),
    )
    val flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Center)
    val itemHeightPx = with(LocalDensity.current) { WheelItemHeight.toPx() }
    val centeredIndex by remember {
        derivedStateOf {
            val offset = listState.firstVisibleItemScrollOffset
            listState.firstVisibleItemIndex + if (offset > itemHeightPx / 2f) 1 else 0
        }
    }
    val centeredYear = (yearRange.first + centeredIndex)
        .coerceIn(yearRange.first, yearRange.last)
    val wheelHeight = WheelItemHeight * WheelVisibleItems
    val wheelPadding = WheelItemHeight * (WheelVisibleItems / 2)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(vertical = 20.dp)) {
                Text(
                    text = "Choose year",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Text(
                    text = "${calendar.displayName} · ${calendar.shortLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(wheelHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .height(WheelItemHeight)
                            .background(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(16.dp),
                            ),
                    )
                    LazyColumn(
                        state = listState,
                        flingBehavior = flingBehavior,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(wheelHeight),
                        contentPadding = PaddingValues(vertical = wheelPadding),
                    ) {
                        items(count = itemCount) { index ->
                            val value = yearRange.first + index
                            val distance = abs(index - centeredIndex)
                            Text(
                                text = value.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = if (distance == 0) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                color = if (distance == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(WheelItemHeight)
                                    .graphicsLayer {
                                        alpha = when (distance) {
                                            0 -> 1f
                                            1 -> 0.55f
                                            else -> 0.25f
                                        }
                                        val scale = 1f - distance.coerceAtMost(2) * 0.08f
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .padding(top = 10.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            onYearSelected(centeredYear)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Text("Set year")
                    }
                }
            }
        }
    }
}
