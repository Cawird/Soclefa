package com.example.localmusicplayer.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {

    val Search: ImageVector by lazy {
        vector("Search") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, false, true, 18f, 11f)
                arcTo(7f, 7f, 0f, false, true, 11f, 18f)
                arcTo(7f, 7f, 0f, false, true, 4f, 11f)
                arcTo(7f, 7f, 0f, false, true, 11f, 4f)
                moveTo(16.2f, 16.2f)
                lineTo(20.5f, 20.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vector("Close") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        vector("Refresh") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f)
                arcTo(7f, 7f, 0f, true, true, 16.9f, 7f)
                moveTo(16.9f, 4f); lineTo(17.5f, 7.6f); lineTo(14f, 7.3f)
            }
        }
    }

    val MoreVert: ImageVector by lazy {
        vector("MoreVert") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 5f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 5f); close()
                moveTo(12f, 12f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 12f); close()
                moveTo(12f, 19f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 19f); close()
            }
        }
    }

    val Play: ImageVector by lazy {
        vector("Play") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8f, 5.5f); lineTo(19f, 12f); lineTo(8f, 18.5f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        vector("Pause") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.5f, 5.5f); lineTo(10.5f, 5.5f); lineTo(10.5f, 18.5f); lineTo(6.5f, 18.5f); close()
                moveTo(13.5f, 5.5f); lineTo(17.5f, 5.5f); lineTo(17.5f, 18.5f); lineTo(13.5f, 18.5f); close()
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        vector("SkipNext") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 6f); lineTo(15f, 12f); lineTo(6f, 18f); close()
                moveTo(16.2f, 6f); lineTo(18.5f, 6f); lineTo(18.5f, 18f); lineTo(16.2f, 18f); close()
            }
        }
    }

    val SkipPrevious: ImageVector by lazy {
        vector("SkipPrevious") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 6f); lineTo(9f, 12f); lineTo(18f, 18f); close()
                moveTo(5.5f, 6f); lineTo(7.8f, 6f); lineTo(7.8f, 18f); lineTo(5.5f, 18f); close()
            }
        }
    }

    val Check: ImageVector by lazy {
        vector("Check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 12.5f); lineTo(9.8f, 17.2f); lineTo(19f, 7.5f)
            }
        }
    }

    val TrackWave: ImageVector by lazy {
        vector("TrackWave") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 11f); lineTo(5.5f, 13f)
                moveTo(9f, 8f); lineTo(9f, 16f)
                moveTo(12.5f, 6f); lineTo(12.5f, 18f)
                moveTo(16f, 9f); lineTo(16f, 15.5f)
                moveTo(16f, 9f); lineTo(19f, 10.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.5f, 15.5f)
                arcTo(2f, 2f, 0f, true, true, 14.49f, 15.5f)
                close()
            }
        }
    }

    val Equalizer: ImageVector by lazy {
        vector("Equalizer") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(5.5f, 13f); lineTo(5.5f, 17f)
                moveTo(9.8f, 7f); lineTo(9.8f, 17f)
                moveTo(14.2f, 10.5f); lineTo(14.2f, 17f)
                moveTo(18.5f, 8.5f); lineTo(18.5f, 17f)
            }
        }
    }

    val Add: ImageVector by lazy {
        vector("Add") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    private fun vector(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()
}
