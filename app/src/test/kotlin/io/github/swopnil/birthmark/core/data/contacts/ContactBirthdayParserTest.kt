package io.github.swopnil.birthmark.core.data.contacts

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ContactBirthdayParserTest {
    @Test
    fun `parses birthdays without a year`() {
        assertThat(ContactBirthdayParser.parse("--02-14"))
            .isEqualTo(ContactBirthday(month = 2, day = 14, year = null))
    }

    @Test
    fun `parses birthdays with a year`() {
        assertThat(ContactBirthdayParser.parse("1990-05-12"))
            .isEqualTo(ContactBirthday(month = 5, day = 12, year = 1990))
    }

    @Test
    fun `parses short month and day values`() {
        assertThat(ContactBirthdayParser.parse("5-2"))
            .isEqualTo(ContactBirthday(month = 5, day = 2, year = null))
    }

    @Test
    fun `rejects invalid birthdays`() {
        assertThat(ContactBirthdayParser.parse("1990-02-30")).isNull()
        assertThat(ContactBirthdayParser.parse("nope")).isNull()
        assertThat(ContactBirthdayParser.parse(null)).isNull()
    }
}
