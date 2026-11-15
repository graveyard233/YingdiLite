package com.graveyard.feature.mine.ui.localBlocklist.format

import java.text.DateFormat
import java.util.Date

internal actual fun formatBlockedDate(blockedAt: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(blockedAt))
