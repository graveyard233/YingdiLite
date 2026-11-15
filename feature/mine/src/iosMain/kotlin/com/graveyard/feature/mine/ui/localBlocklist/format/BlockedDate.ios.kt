package com.graveyard.feature.mine.ui.localBlocklist.format

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle

internal actual fun formatBlockedDate(blockedAt: Long): String = NSDateFormatter().apply {
    dateStyle = NSDateFormatterMediumStyle
    timeStyle = NSDateFormatterNoStyle
}.stringFromDate(NSDate(timeIntervalSince1970 = blockedAt / 1_000.0))
