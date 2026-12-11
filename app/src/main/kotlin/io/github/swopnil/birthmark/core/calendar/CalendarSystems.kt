package io.github.swopnil.birthmark.core.calendar

object CalendarSystems {
    private val builtIn: List<CalendarSystem> = listOf(
        GregorianCalendarSystem,
        BikramSambatCalendarSystem,
        ChineseCalendarSystem,
        HijriCalendarSystem,
        HinduCalendarSystem,
        BengaliCalendarSystem,
        PersianCalendarSystem,
    )

    val gregorian: CalendarSystem = GregorianCalendarSystem
    val bikramSambat: CalendarSystem = BikramSambatCalendarSystem
    val chineseLunisolar: CalendarSystem = ChineseCalendarSystem
    val hijri: CalendarSystem = HijriCalendarSystem
    val hinduLunisolar: CalendarSystem = HinduCalendarSystem
    val bengali: CalendarSystem = BengaliCalendarSystem
    val persian: CalendarSystem = PersianCalendarSystem

    val all: List<CalendarSystem> = builtIn
    val allIds: Set<String> = all.mapTo(LinkedHashSet()) { it.id }
    val default: CalendarSystem = gregorian

    fun byId(id: String): CalendarSystem? = all.firstOrNull { it.id == id }

    fun active(ids: Set<String>): List<CalendarSystem> =
        all.filter { it.id in ids }.ifEmpty { all }

    fun yearRange(calendar: CalendarSystem): IntRange = when (calendar.id) {
        bikramSambat.id -> BikramSambatCalendarSystem.supportedYears
        chineseLunisolar.id -> ChineseCalendarSystem.supportedYears
        hijri.id -> HijriCalendarSystem.supportedYears
        hinduLunisolar.id -> HinduCalendarSystem.supportedYears
        else -> 1..9999
    }

    fun shortLabel(calendar: CalendarSystem): String = calendar.shortLabel

    fun choiceLabel(calendar: CalendarSystem): String = when (calendar.id) {
        gregorian.id -> "AD · Gregorian"
        bikramSambat.id -> "BS · Bikram Sambat"
        chineseLunisolar.id -> "CN · Chinese lunisolar"
        hijri.id -> "AH · Islamic Hijri"
        hinduLunisolar.id -> "HL · Hindu lunisolar"
        bengali.id -> "BN · Bengali"
        persian.id -> "AP · Persian solar"
        else -> calendar.displayName
    }

    fun description(calendar: CalendarSystem): String = when (calendar.id) {
        gregorian.id -> "January to December"
        bikramSambat.id -> "Nepali solar calendar"
        chineseLunisolar.id -> "Lunar months with leap months"
        hijri.id -> "Umm al-Qura, 12 lunar months"
        hinduLunisolar.id -> "North Indian Purnimanta"
        bengali.id -> "Bangla solar calendar"
        persian.id -> "Solar Hijri calendar"
        else -> "${calendar.monthNames.size} months"
    }
}
