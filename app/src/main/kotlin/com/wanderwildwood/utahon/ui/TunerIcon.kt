package com.wanderwildwood.utahon.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Tuner's own tuning fork, from its launcher icon without the ring, so the button on a song's
 * bar looks like the app it opens. Drawn a little heavier than there, to sit evenly beside the
 * pencil and More.
 */
object TunerIcon {
    private const val FORK = "M31,21.5 V38 C31,44 35,47.5 40.5,47.5 C46,47.5 50,44 50,38 V21.5"
    private const val STEM = "M40.5,47.5 V59.5"

    val Fork: ImageVector = ImageVector.Builder(
        name = "Tuner",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 38f,
        viewportHeight = 39f,
    )
        .addGroup(name = "Tuner", translationX = -21.5f, translationY = -21f)
        .apply {
            listOf(FORK, STEM).forEach {
                addPath(
                    pathData = PathParser().parsePathString(it).toNodes(),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 3.4f,
                    strokeLineCap = StrokeCap.Round,
                )
            }
        }
        .clearGroup()
        .build()
}
