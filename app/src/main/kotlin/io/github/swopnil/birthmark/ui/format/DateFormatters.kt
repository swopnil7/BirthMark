package io.github.swopnil.birthmark.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import io.github.swopnil.birthmark.ui.theme.LocalDateFormatStyle
import java.time.format.DateTimeFormatter

data class DateFormatters(
    val full: DateTimeFormatter,
    val short: DateTimeFormatter,
    val weekday: DateTimeFormatter,
    val fullWithWeekday: DateTimeFormatter,
)

@Composable
fun rememberDateFormatters(): DateFormatters {
    val style = LocalDateFormatStyle.current
    val locale = LocalConfiguration.current.locales[0]
    return remember(style, locale) {
        DateFormatters(
            full = style.fullFormatter(locale),
            short = style.shortFormatter(locale),
            weekday = style.weekdayFormatter(locale),
            fullWithWeekday = style.fullWithWeekdayFormatter(locale),
        )
    }
}
