package com.graveyard.feature.mine.ui.readHistory

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal actual class ReadHistoryDateFormatter actual constructor() {
    private val locale: Locale = Locale.getDefault()
    private val dayFormatWithYear: DateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
    private val dayFormatWithoutYear: DateFormat = SimpleDateFormat(
        // Skeleton "MMMd" yields the locale's own month/day order, e.g. "11月22日" or "Nov 22".
        android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMd"),
        locale,
    )
    private val weekdayFormat = SimpleDateFormat("EEEE", locale)
    private val shortWeekdayFormat = android.icu.text.SimpleDateFormat("EEEEE", locale)
    private val timeFormat = DateFormat.getTimeInstance(DateFormat.SHORT, locale)

    actual fun format(epochSeconds: Long): ReadHistoryDate = format(Date(epochSeconds * 1_000))

    actual fun daysEndingAt(epochSeconds: Long, count: Int): List<ReadHistoryDate> {
        val cursor = Calendar.getInstance(locale).apply {
            timeInMillis = epochSeconds * 1_000
            add(Calendar.DAY_OF_MONTH, 1 - count)
        }
        return List(count) {
            format(cursor.time).also { cursor.add(Calendar.DAY_OF_MONTH, 1) }
        }
    }

    private fun format(date: Date): ReadHistoryDate {
        val calendar = Calendar.getInstance(locale)
        val currentYear = calendar.get(Calendar.YEAR)
        calendar.time = date
        val dayFormat = if (calendar.get(Calendar.YEAR) == currentYear) dayFormatWithoutYear else dayFormatWithYear
        val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
        val weekdayIndex = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return ReadHistoryDate(
            dayStartEpochSeconds = calendar.timeInMillis / 1_000,
            dayOfMonth = dayOfMonth,
            weekdayIndex = weekdayIndex,
            day = dayFormat.format(date),
            weekday = weekdayFormat.format(date),
            shortWeekday = shortWeekdayFormat.format(date),
            time = timeFormat.format(date),
        )
    }
}
