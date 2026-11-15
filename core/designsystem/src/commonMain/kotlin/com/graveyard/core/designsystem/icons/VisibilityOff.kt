package com.graveyard.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Matches the hidden-content icon in the local block UI preview.
internal val visibilityOff = ImageVector.Builder(
    name = "VisibilityOff", defaultWidth = 24.dp, defaultHeight = 24.dp,
    viewportWidth = 24f, viewportHeight = 24f,
).addPath(
    pathData = addPathNodes(
        "M3 3l18 18 M10.6 10.6a2 2 0 0 0 2.8 2.8 " +
            "M9.8 5.2A10.6 10.6 0 0 1 12 5c6 0 10 7 10 7a18 18 0 0 1-3 3.7 " +
            "M6.3 6.3A19.2 19.2 0 0 0 2 12s4 7 10 7a11.7 11.7 0 0 0 5.7-1.3",
    ),
    fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f,
    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
).build()
