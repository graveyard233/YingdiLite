package com.graveyard.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Material Icons, 24px (Apache 2.0), matching the existing toolbar icons.
internal val personAdd = relationshipIcon(
    "PersonAdd",
    "M15 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4z " +
        "M6 10V7H4v3H1v2h3v3h2v-3h3v-2H6z M15 14c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
)
internal val personRemove = relationshipIcon(
    "PersonRemove",
    "M15 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4z " +
        "M1 10h8v2H1z M15 14c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
)
internal val block = relationshipIcon(
    "Block",
    "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z " +
        "M4 12c0-4.42 3.58-8 8-8 1.85 0 3.55.63 4.9 1.69L5.69 16.9A7.94 7.94 0 0 1 4 12z " +
        "M12 20a7.94 7.94 0 0 1-4.9-1.69L18.31 7.1A7.94 7.94 0 0 1 20 12c0 4.42-3.58 8-8 8z",
)

private fun relationshipIcon(name: String, path: String): ImageVector = ImageVector.Builder(
    name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
).addPath(
    pathData = addPathNodes(path), pathFillType = PathFillType.NonZero, fill = SolidColor(Color.Black),
).build()
