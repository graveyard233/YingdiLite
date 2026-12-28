package com.graveyard.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

internal val searchIcon = toolbarIcon(
    "Search",
    "M9.5,3a6.5,6.5 0,1 0,4.02,11.6L19,20.08 20.08,19 14.6,13.52A6.5,6.5 0,0 0,9.5,3Z" +
        "M9.5,5a4.5,4.5 0,1 1,0,9 4.5,4.5 0,0 1,0,-9Z",
)

internal val tuneIcon = toolbarIcon(
    "Tune",
    "M3,6h4V4h2v6H7V8H3Z M11,6h10v2H11Z " +
        "M3,11h10v2H3Z M15,9h2v2h4v2h-4v2h-2Z " +
        "M3,16h4v-2h2v6H7v-2H3Z M11,16h10v2H11Z",
)

internal val notificationsIcon = toolbarIcon(
    "Notifications",
    "M12,22a2,2 0,0 0,2,-2h-4a2,2 0,0 0,2,2Z " +
        "M18,16V10a6,6 0,0 0,-5,-5.91V2h-2v2.09A6,6 0,0 0,6,10v6l-2,2v1h16v-1Z " +
        "M8,17V10a4,4 0,0 1,8,0v7Z",
)

internal val commentIcon = toolbarIcon(
    "Comment",
    "M6,14H18V12H6v2Z M6,11H18V9H6v2Z M6,8H18V6H6v2Z " +
        "M22,22L18,18H4Q3.18,18 2.59,17.41T2,16V4Q2,3.17 2.59,2.59T4,2H20q0.83,0 1.41,0.59T22,4V22Z " +
        "M4,16H18.85L20,17.13V4H4V16Z m0,0V4V16Z",
)

internal val editIcon = toolbarIcon(
    "Edit",
    "M5,19H6.43L16.2,9.23L14.78,7.8L5,17.58V19Z " +
        "M3,21V16.75L16.2,3.57Q16.5,3.3 16.86,3.15T17.63,3q0.4,0 0.78,0.15T19.05,3.6L20.43,5 " +
        "q0.3,0.27 0.44,0.65T21,6.4q0,0.4 -0.14,0.76T20.43,7.82L7.25,21H3Z " +
        "M19,6.4L17.6,5L19,6.4Z M15.48,8.52L14.78,7.8L16.2,9.23L15.48,8.52Z",
)

internal val imageIcon = toolbarIcon(
    "Image",
    "M5,3h14a2,2 0,0 1,2,2v14a2,2 0,0 1,-2,2H5a2,2 0,0 1,-2,-2V5a2,2 0,0 1,2,-2Z " +
        "M5,5v14h14V5Z M6,17l4,-5 3,3 2,-3 3,5Z M8.5,6.5a1.5,1.5 0,1 1,0,3 1.5,1.5 0,0 1,0,-3Z",
)

// Google Material Icons, 24px (Apache 2.0).
internal val contentCopyIcon = toolbarIcon(
    "ContentCopy",
    "M16,1H4C2.9,1 2,1.9 2,3v14h2V3h12V1z M19,5H8c-1.1,0 -2,0.9 -2,2v14" +
        "c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2z M19,21H8V7h11v14z",
)

// Google Material Icons, 24px (Apache 2.0).
internal val linkIcon = toolbarIcon(
    "Link",
    "M3.9 12c0-1.71 1.39-3.1 3.1-3.1h4V7H7c-2.76 0-5 2.24-5 5s2.24 5 5 5h4v-1.9H7c-1.71 0-3.1-1.39-3.1-3.1z " +
        "M8 13h8v-2H8v2z M17 7h-4v1.9h4c1.71 0 3.1 1.39 3.1 3.1s-1.39 3.1-3.1 3.1h-4V17h4c2.76 0 5-2.24 5-5s-2.24-5-5-5z",
)

internal val shareIcon = toolbarIcon(
    "Share",
    "M18,16.08c-.76,0-1.44.3-1.96.77L8.91,12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11C16.48,7.71 17.16,8 18,8c1.66,0 3-1.34 3-3s-1.34-3-3-3-3,1.34-3,3c0,.24.04.47.09.7L8.04,9.81C7.52,9.31 6.84,9 6,9c-1.66,0-3,1.34-3,3s1.34,3 3,3c.84,0 1.52-.31 2.04-.81l7.12,4.16c-.05.21-.08.43-.08.65 0,1.61 1.31,2.92 2.92,2.92S21,20.61 21,19s-1.31-2.92-3-2.92Z",
)

internal val refreshIcon = toolbarIcon(
    "Refresh",
    "M17.65,6.35A8,8 0,1 0,20,12H18a6,6 0,1 1,-1.76,-4.24L13,11h8V3Z",
)

// Google Material Icons, 24px (Apache 2.0).
internal val addIcon = toolbarIcon(
    "Add",
    "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z",
)

internal val closeIcon = toolbarIcon(
    "Close",
    "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 " +
        "5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z",
)

internal val palette = toolbarIcon(
    "Palette",
    "M12 3C7.03 3 3 7.03 3 12s4.03 9 9 9h1a2 2 0 0 0 2-2c0-.55-.22-1.05-.59-1.41-.36-.36-.59-.86-.59-1.41 0-1.1.9-2 2-2h2.37c2.11 0 3.63-1.71 3.63-3.8C22 6.58 17.52 3 12 3zm-5.5 9a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm3-4A1.5 1.5 0 1 1 9.5 5a1.5 1.5 0 0 1 0 3zm5 0A1.5 1.5 0 1 1 14.5 5a1.5 1.5 0 0 1 0 3zm3 4a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z",
)

internal val language = toolbarIcon(
    "Language",
    "M12.87 15.07l-2.54-2.51.03-.03A17.52 17.52 0 0 0 14.07 6H17V4h-7V2H8v2H1v2h11.17A15.77 15.77 0 0 1 9 11.35 15.7 15.7 0 0 1 6.65 8h-2a17.4 17.4 0 0 0 3 4.5l-5.1 5.01L4 19l5-5 3.11 3.11.76-2.04zM18.5 10h-2L12 22h2l1.12-3h4.75L21 22h2l-4.5-12zm-2.62 7 1.62-4.33L19.12 17h-3.24z",
)

// Google Material Icons, 24px (Apache 2.0).
internal val globeIcon = toolbarIcon(
    "Globe",
    "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2z " +
        "m6.93 6h-2.95c-.32-1.25-.78-2.45-1.38-3.56 1.84.63 3.37 1.91 4.33 3.56z " +
        "M12 4.04c.83 1.2 1.48 2.53 1.91 3.96h-3.82c.43-1.43 1.08-2.76 1.91-3.96z " +
        "M4.26 14C4.1 13.36 4 12.69 4 12s.1-1.36.26-2h3.38c-.08.66-.14 1.32-.14 2 0 .68.06 1.34.14 2H4.26z " +
        "m.82 2h2.95c.32 1.25.78 2.45 1.38 3.56-1.84-.63-3.37-1.9-4.33-3.56z " +
        "m2.95-8H5.08c.96-1.66 2.49-2.93 4.33-3.56C8.81 5.55 8.35 6.75 8.03 8z " +
        "M12 19.96c-.83-1.2-1.48-2.53-1.91-3.96h3.82c-.43 1.43-1.08 2.76-1.91 3.96z " +
        "M14.34 14H9.66c-.09-.66-.16-1.32-.16-2 0-.68.07-1.35.16-2h4.68c.09.65.16 1.32.16 2 0 .68-.07 1.34-.16 2z " +
        "m.25 5.56c.6-1.11 1.06-2.31 1.38-3.56h2.95c-.96 1.65-2.49 2.93-4.33 3.56z " +
        "M16.36 14c.08-.66.14-1.32.14-2 0-.68-.06-1.34-.14-2h3.38c.16.64.26 1.31.26 2s-.1 1.36-.26 2h-3.38z",
)

internal val info = toolbarIcon(
    "Info",
    "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z",
)

internal val storage = toolbarIcon(
    "Storage",
    "M20 6H4c-1.1 0-2 .9-2 2v8c0 1.1 .9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm0 10H4V8h16v8zm-14-6h2v2H6zm4 0h8v2h-8z",
)

internal val chevronRight = toolbarIcon(
    "ChevronRight",
    "M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z",
)

internal val expandMore = toolbarIcon(
    "ExpandMore",
    "M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6z",
)

internal val logoutIcon = toolbarIcon(
    "Logout",
    "M10 17l5-5-5-5v3H3v4h7v3z M19 3H5c-1.1 0-2 .9-2 2v3h2V5h14v14H5v-3H3v3c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z",
)

internal val playArrowIcon = toolbarIcon(
    "PlayArrow",
    "M8 5v14l11-7z",
)

internal val clockIcon = toolbarIcon(
    "Clock",
    "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20zM12 4a8 8 0 1 0 0 16 8 8 0 1 0 0-16z" +
        "M11 6h2v5.5l3.7 2.2-1 1.7L11 12.6z",
)

internal val swapVertIcon = toolbarIcon(
    "SwapVert",
    "M16 17.01V10h-2v7.01h-3L15 21l4-3.99h-3zM9 3 5 6.99h3V14h2V6.99h3L9 3z",
)

internal val arcaneDustIcon = toolbarIcon(
    "ArcaneDust",
    "M12 2 6.5 11 12 22l5.5-11L12 2zm0 3.84L15.08 11 12 17.16 8.92 11 12 5.84z",
)

private fun toolbarIcon(name: String, path: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(path),
        pathFillType = PathFillType.EvenOdd,
        fill = SolidColor(Color.Black),
    ).build()
