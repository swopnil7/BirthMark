package io.github.swopnil.birthmark.feature.editor

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.GregorianCalendarSystem
import io.github.swopnil.birthmark.core.model.EventType
import org.junit.Test

class EditorValidationTest {
    @Test
    fun `requires a name only for the person editor`() {
        assertThat(
            validateEditorForm(
                calendar = GregorianCalendarSystem,
                date = CalendarDate(2024, 1, 1),
                type = null,
                title = "",
                name = "  ",
            ),
        ).isEqualTo(EDITOR_NAME_ERROR)
        assertThat(
            validateEditorForm(
                calendar = GregorianCalendarSystem,
                date = CalendarDate(2024, 1, 1),
                type = null,
                title = "",
                name = "Asha",
            ),
        ).isNull()
    }

    @Test
    fun `rejects a date that does not exist in the calendar`() {
        assertThat(
            validateEditorForm(
                calendar = GregorianCalendarSystem,
                date = CalendarDate(2023, 2, 29),
                type = null,
                title = "",
            ),
        ).isEqualTo(EDITOR_DATE_ERROR)
    }

    @Test
    fun `other events require a title`() {
        assertThat(
            validateEditorForm(
                calendar = GregorianCalendarSystem,
                date = CalendarDate(2024, 2, 29),
                type = EventType.OTHER,
                title = " ",
            ),
        ).isEqualTo(EDITOR_TITLE_ERROR)
        assertThat(
            validateEditorForm(
                calendar = GregorianCalendarSystem,
                date = CalendarDate(2024, 2, 29),
                type = EventType.OTHER,
                title = "Concert",
            ),
        ).isNull()
        assertThat(
            validateEditorForm(
                calendar = GregorianCalendarSystem,
                date = CalendarDate(2024, 2, 29),
                type = EventType.ANNIVERSARY,
                title = "",
            ),
        ).isNull()
    }
}
