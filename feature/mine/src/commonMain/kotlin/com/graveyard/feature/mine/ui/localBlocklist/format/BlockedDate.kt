package com.graveyard.feature.mine.ui.localBlocklist.format

/** A local-calendar date, formatted using the device locale. */
internal expect fun formatBlockedDate(blockedAt: Long): String
