package com.graveyard.feature.mine.ui.readHistory

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970

internal actual class ReadHistoryDateFormatter actual constructor() {
    private val dayFormatWithYear = NSDateFormatter().apply { dateStyle = NSDateFormatterMediumStyle }
    private val dayFormatWithoutYear = NSDateFormatter().apply {
        // Template "MMMd" yields the locale's own month/day order, e.g. "11月22日" or "Nov 22".
        setLocalizedDateFormatFromTemplate("MMMd")
    }
    private val weekdayFormat = NSDateFormatter().apply { dateFormat = "EEEE" }
    private val shortWeekdayFormat = NSDateFormatter().apply { dateFormat = "EEEEE" }
    private val timeFormat = NSDateFormatter().apply { timeStyle = NSDateFormatterShortStyle }
    private val calendar = NSCalendar.currentCalendar

    actual fun format(epochSeconds: Long): ReadHistoryDate =
        format(NSDate.dateWithTimeIntervalSince1970(epochSeconds.toDouble()))

    actual fun daysEndingAt(epochSeconds: Long, count: Int): List<ReadHistoryDate> {
        val end = NSDate.dateWithTimeIntervalSince1970(epochSeconds.toDouble())
        return List(count) { index ->
            val offset = (index + 1 - count).toLong()
            format(checkNotNull(calendar.dateByAddingUnit(NSCalendarUnitDay, offset, end, 0uL)))
        }
    }

    private fun format(date: NSDate): ReadHistoryDate {
        val dayFormat = if (isCurrentYear(date)) dayFormatWithoutYear else dayFormatWithYear
        return ReadHistoryDate(
            dayStartEpochSeconds = calendar.startOfDayForDate(date).timeIntervalSince1970.toLong(),
            dayOfMonth = calendar.component(NSCalendarUnitDay, fromDate = date).toInt(),
            weekdayIndex = (calendar.component(NSCalendarUnitWeekday, fromDate = date).toInt() + 5) % 7,
            day = dayFormat.stringFromDate(date),
            weekday = weekdayFormat.stringFromDate(date),
            shortWeekday = shortWeekdayFormat.stringFromDate(date),
            time = timeFormat.stringFromDate(date),
        )
    }

    private fun isCurrentYear(date: NSDate): Boolean =
        calendar.component(NSCalendarUnitYear, fromDate = date) ==
            calendar.component(NSCalendarUnitYear, fromDate = NSDate())
}
