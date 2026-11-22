package com.graveyard.feature.mine.ui.readHistory

/** Local calendar day and its display labels. [weekdayIndex] starts at zero on Monday. */
internal data class ReadHistoryDate(
    val dayStartEpochSeconds: Long,
    val dayOfMonth: Int,
    val weekdayIndex: Int,
    val day: String,
    val weekday: String,
    val shortWeekday: String,
    val time: String,
)

internal expect class ReadHistoryDateFormatter() {
    fun format(epochSeconds: Long): ReadHistoryDate
    fun daysEndingAt(epochSeconds: Long, count: Int): List<ReadHistoryDate>
}
