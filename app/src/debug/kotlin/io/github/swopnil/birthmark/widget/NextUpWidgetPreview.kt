package io.github.swopnil.birthmark.widget

import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview

private val sampleEntries = listOf(
    WidgetEntry(
        personId = 1L,
        name = "Asha Sharma",
        initials = "AS",
        subtitle = "Birthday",
        countdown = "Today",
        date = "Dec 11",
    ),
    WidgetEntry(
        personId = 2L,
        name = "Bikash Karki",
        initials = "BK",
        subtitle = "Birthday · turns 31",
        countdown = "Tomorrow",
        date = "Dec 12",
    ),
    WidgetEntry(
        personId = 3L,
        name = "Chandra Thapa",
        initials = "CT",
        subtitle = "Wedding anniversary",
        countdown = "in 4 days",
        date = "Dec 15",
    ),
)

private val sampleStrings = WidgetStrings(
    title = "Next up",
    seeAll = "See all",
    emptyTitle = "Nothing coming up",
    emptyBody = "Add birthdays and events to see them here",
)

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 170)
@Composable
private fun NextUpWidgetPreview() {
    GlanceTheme {
        NextUpContent(
            entries = sampleEntries,
            strings = sampleStrings,
            variant = WidgetVariant.TWO_ROW,
        )
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 80)
@Composable
private fun NextUpCompactWidgetPreview() {
    GlanceTheme {
        NextUpContent(
            entries = sampleEntries,
            strings = sampleStrings,
            variant = WidgetVariant.ONE_ROW,
        )
    }
}
